package com.hualo.cleanroom.mcs

import java.io.Closeable
import java.io.IOException
import java.net.InetSocketAddress
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

interface McsTransport : Closeable {
    fun writeVersion()
    fun writeFrame(tag: Int, payload: ByteArray)
    fun readVersion(): Int
    fun readFrame(): McsProtocol.Frame?
}

class SocketMcsTransport(
    host: String = McsProtocol.HOST,
    port: Int = McsProtocol.PORT,
    connectTimeoutMillis: Int = 15_000,
    readTimeoutMillis: Int = 0,
    socketFactory: SSLSocketFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
) : McsTransport {
    private val socket: SSLSocket = (socketFactory.createSocket() as SSLSocket).apply {
        useClientMode = true
        sslParameters = sslParameters.apply {
            endpointIdentificationAlgorithm = "HTTPS"
        }
        connect(InetSocketAddress(host, port), connectTimeoutMillis)
        soTimeout = readTimeoutMillis
        startHandshake()
    }
    private val writer = McsStreamWriter(socket.outputStream)
    private val reader = McsStreamReader(socket.inputStream)

    override fun writeVersion() = writer.writeVersion()

    override fun writeFrame(tag: Int, payload: ByteArray) = writer.writeFrame(tag, payload)

    override fun readVersion(): Int = reader.readVersion()

    override fun readFrame(): McsProtocol.Frame? = reader.readFrame()

    override fun close() {
        try {
            socket.close()
        } catch (_: IOException) {
        }
    }
}

interface McsListener {
    fun onConnected(response: McsLoginResponse) = Unit
    fun onMessage(message: McsDataMessage) = Unit
    fun onError(error: Throwable) = Unit
}

class McsClient(
    private val transport: McsTransport,
    private val listener: McsListener,
    private val heartbeatIntervalMillis: Long = 5L * 60L * 1000L
) : Closeable {
    private val writeLock = Any()
    private var running = false
    private var streamId = 0
    private var lastStreamIdReceived = 0
    private var readThread: Thread? = null
    private var heartbeatThread: Thread? = null

    fun connect(login: McsLoginRequest): McsLoginResponse {
        synchronized(writeLock) {
            transport.writeFrame(
                McsProtocol.TAG_LOGIN_REQUEST,
                McsCodec.encodeLoginRequest(login)
            )
        }
        val frame = transport.readFrame()
            ?: throw IOException("MCS closed before the login response")
        if (frame.tag != McsProtocol.TAG_LOGIN_RESPONSE) {
            throw IOException("Unexpected MCS tag ${frame.tag} during login")
        }
        val response = McsCodec.decodeLoginResponse(frame.payload)
        val error = response.error
        if (error != null) {
            throw IOException("MCS login failed: ${error.code} ${error.message ?: ""}".trim())
        }
        listener.onConnected(response)
        response.streamId?.let { lastStreamIdReceived = it }
        return response
    }

    fun start() {
        if (running) return
        running = true
        readThread = Thread({
            try {
                while (running) {
                    if (!pollOnce()) break
                }
            } catch (error: Throwable) {
                if (running) listener.onError(error)
            } finally {
                running = false
            }
        }, "hualo-mcs-read").apply {
            isDaemon = true
            start()
        }

        if (heartbeatIntervalMillis > 0) {
            heartbeatThread = Thread({
                while (running) {
                    try {
                        Thread.sleep(heartbeatIntervalMillis)
                        if (running) sendHeartbeat()
                    } catch (_: InterruptedException) {
                        return@Thread
                    } catch (error: Throwable) {
                        if (running) listener.onError(error)
                        return@Thread
                    }
                }
            }, "hualo-mcs-heartbeat").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun pollOnce(): Boolean {
        val frame = transport.readFrame() ?: return false
        when (frame.tag) {
            McsProtocol.TAG_HEARTBEAT_PING -> {
                val ping = McsCodec.decodeHeartbeat(frame.payload)
                ping.streamId?.let { lastStreamIdReceived = it }
                sendHeartbeatAck()
            }
            McsProtocol.TAG_DATA_MESSAGE_STANZA -> {
                val message = McsCodec.decodeDataMessage(frame.payload)
                message.streamId?.let { lastStreamIdReceived = it }
                listener.onMessage(message)
                val persistentId = message.persistentId ?: message.id
                if (!persistentId.isNullOrEmpty()) {
                    sendSelectiveAck(listOf(persistentId))
                }
                sendStreamAck()
            }
            McsProtocol.TAG_CLOSE -> return false
            McsProtocol.TAG_IQ_STANZA -> Unit
        }
        return true
    }

    fun sendHeartbeat() {
        synchronized(writeLock) {
            val heartbeat = McsHeartbeat(
                streamId = ++streamId,
                lastStreamIdReceived = lastStreamIdReceived
            )
            transport.writeFrame(
                McsProtocol.TAG_HEARTBEAT_PING,
                McsCodec.encodeHeartbeatPing(heartbeat)
            )
        }
    }

    fun sendSelectiveAck(ids: List<String>) {
        if (ids.isEmpty()) return
        synchronized(writeLock) {
            transport.writeFrame(
                McsProtocol.TAG_IQ_STANZA,
                McsCodec.encodeSelectiveAckIq(
                    McsSelectiveAck(ids),
                    lastStreamIdReceived
                )
            )
        }
    }

    fun sendStreamAck() {
        synchronized(writeLock) {
            transport.writeFrame(
                McsProtocol.TAG_IQ_STANZA,
                McsCodec.encodeStreamAck(
                    McsStreamAck(
                        lastStreamIdReceived = lastStreamIdReceived,
                        status = 0L
                    )
                )
            )
        }
    }

    fun sendHeartbeatAck() {
        synchronized(writeLock) {
            val heartbeat = McsHeartbeat(
                streamId = ++streamId,
                lastStreamIdReceived = lastStreamIdReceived
            )
            transport.writeFrame(
                McsProtocol.TAG_HEARTBEAT_ACK,
                McsCodec.encodeHeartbeatAck(heartbeat)
            )
        }
    }

    override fun close() {
        running = false
        readThread?.interrupt()
        heartbeatThread?.interrupt()
        transport.close()
    }
}
