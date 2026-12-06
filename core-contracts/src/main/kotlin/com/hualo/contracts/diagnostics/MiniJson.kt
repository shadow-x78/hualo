package com.hualo.contracts.diagnostics

sealed interface JsonValue {
    data class Obj(val fields: Map<String, JsonValue>) : JsonValue
    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Num(val value: Double) : JsonValue
    data class Bool(val value: Boolean) : JsonValue
    data object Null : JsonValue
}

object MiniJson {

    fun write(value: Any?): String = Writer().write(value)

    fun writeValue(value: JsonValue): String = Writer().write(value)

    fun parse(text: String): JsonValue = Parser(text).parse()

    fun obj(vararg fields: Pair<String, Any?>): JsonValue.Obj =
        JsonValue.Obj(fields.associate { (key, value) -> key to toValue(value) })

    fun arr(items: Iterable<Any?>): JsonValue.Arr = JsonValue.Arr(items.map(::toValue))

    fun toValue(value: Any?): JsonValue = when (value) {
        null -> JsonValue.Null
        is JsonValue -> value
        is String -> JsonValue.Str(value)
        is Boolean -> JsonValue.Bool(value)
        is Byte -> JsonValue.Num(value.toDouble())
        is Short -> JsonValue.Num(value.toDouble())
        is Int -> JsonValue.Num(value.toDouble())
        is Long -> JsonValue.Num(value.toDouble())
        is Float -> JsonValue.Num(value.toDouble())
        is Double -> JsonValue.Num(value)
        is Map<*, *> -> JsonValue.Obj(value.entries.associate { (key, item) -> key.toString() to toValue(item) })
        is Iterable<*> -> JsonValue.Arr(value.map(::toValue))
        is Array<*> -> JsonValue.Arr(value.map(::toValue))
        is BooleanArray -> JsonValue.Arr(value.map { JsonValue.Bool(it) })
        is IntArray -> JsonValue.Arr(value.map { JsonValue.Num(it.toDouble()) })
        is LongArray -> JsonValue.Arr(value.map { JsonValue.Num(it.toDouble()) })
        else -> JsonValue.Str(value.toString())
    }

    private class Writer {
        private val out = StringBuilder()

        fun write(value: Any?): String {
            out.setLength(0)
            writeValue(toValue(value))
            return out.toString()
        }

        fun writeValue(value: JsonValue) {
            when (value) {
                is JsonValue.Obj -> {
                    out.append('{')
                    var first = true
                    for ((key, item) in value.fields) {
                        if (!first) out.append(',')
                        first = false
                        writeString(key)
                        out.append(':')
                        writeValue(item)
                    }
                    out.append('}')
                }
                is JsonValue.Arr -> {
                    out.append('[')
                    value.items.forEachIndexed { index, item ->
                        if (index > 0) out.append(',')
                        writeValue(item)
                    }
                    out.append(']')
                }
                is JsonValue.Str -> writeString(value.value)
                is JsonValue.Num -> writeNumber(value.value)
                is JsonValue.Bool -> out.append(if (value.value) "true" else "false")
                JsonValue.Null -> out.append("null")
            }
        }

        private fun writeNumber(value: Double) {
            if (!value.isFinite()) {
                out.append("null")
            } else if (value == Math.floor(value) && Math.abs(value) < 9.0E15) {
                out.append(value.toLong())
            } else {
                out.append(value)
            }
        }

        private fun writeString(value: String) {
            out.append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> out.append("\\\"")
                    '\\' -> out.append("\\\\")
                    '\b' -> out.append("\\b")
                    '\u000C' -> out.append("\\f")
                    '\n' -> out.append("\\n")
                    '\r' -> out.append("\\r")
                    '\t' -> out.append("\\t")
                    else -> if (ch < ' ') {
                        out.append("\\u")
                        out.append(Integer.toHexString(ch.code).padStart(4, '0'))
                    } else {
                        out.append(ch)
                    }
                }
            }
            out.append('"')
        }
    }

    private class Parser(private val text: String) {
        private var position = 0

        fun parse(): JsonValue {
            skipWhitespace()
            val value = readValue()
            skipWhitespace()
            require(position == text.length) { "Unexpected trailing data at index $position" }
            return value
        }

        private fun readValue(): JsonValue {
            skipWhitespace()
            require(position < text.length) { "Unexpected end of input" }
            return when (val ch = text[position]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> JsonValue.Str(readString())
                't' -> readLiteral("true", JsonValue.Bool(true))
                'f' -> readLiteral("false", JsonValue.Bool(false))
                'n' -> readLiteral("null", JsonValue.Null)
                else -> {
                    require(ch == '-' || ch.isDigit()) { "Unexpected character '$ch' at index $position" }
                    readNumber()
                }
            }
        }

        private fun readObject(): JsonValue.Obj {
            expect('{')
            skipWhitespace()
            val fields = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                position++
                return JsonValue.Obj(fields)
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                fields[key] = readValue()
                skipWhitespace()
                when (val ch = peek()) {
                    ',' -> position++
                    '}' -> {
                        position++
                        return JsonValue.Obj(fields)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $position but found '$ch'")
                }
            }
        }

        private fun readArray(): JsonValue.Arr {
            expect('[')
            skipWhitespace()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                position++
                return JsonValue.Arr(items)
            }
            while (true) {
                items.add(readValue())
                skipWhitespace()
                when (val ch = peek()) {
                    ',' -> position++
                    ']' -> {
                        position++
                        return JsonValue.Arr(items)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $position but found '$ch'")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val builder = StringBuilder()
            while (true) {
                require(position < text.length) { "Unterminated string" }
                val ch = text[position++]
                when (ch) {
                    '"' -> return builder.toString()
                    '\\' -> {
                        require(position < text.length) { "Unterminated escape" }
                        when (val escape = text[position++]) {
                            '"' -> builder.append('"')
                            '\\' -> builder.append('\\')
                            '/' -> builder.append('/')
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                require(position + 4 <= text.length) { "Incomplete unicode escape" }
                                val hex = text.substring(position, position + 4)
                                position += 4
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape $hex")
                                builder.append(code.toChar())
                            }
                            else -> throw IllegalArgumentException("Invalid escape \\$escape")
                        }
                    }
                    else -> builder.append(ch)
                }
            }
        }

        private fun readNumber(): JsonValue.Num {
            val start = position
            if (peek() == '-') position++
            while (position < text.length && text[position].isDigit()) position++
            if (position < text.length && text[position] == '.') {
                position++
                while (position < text.length && text[position].isDigit()) position++
            }
            if (position < text.length && (text[position] == 'e' || text[position] == 'E')) {
                position++
                if (position < text.length && (text[position] == '+' || text[position] == '-')) position++
                while (position < text.length && text[position].isDigit()) position++
            }
            val raw = text.substring(start, position)
            val value = raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$raw'")
            return JsonValue.Num(value)
        }

        private fun readLiteral(literal: String, value: JsonValue): JsonValue {
            require(text.startsWith(literal, position)) { "Expected '$literal' at index $position" }
            position += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (position < text.length && text[position].isWhitespace()) position++
        }

        private fun expect(ch: Char) {
            require(position < text.length && text[position] == ch) {
                "Expected '$ch' at index $position"
            }
            position++
        }

        private fun peek(): Char {
            require(position < text.length) { "Unexpected end of input" }
            return text[position]
        }
    }
}
