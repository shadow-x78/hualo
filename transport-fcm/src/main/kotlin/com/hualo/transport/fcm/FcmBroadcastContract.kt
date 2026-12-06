package com.hualo.transport.fcm

object FcmBroadcastContract {
    const val ACTION_RECEIVE = "com.google.android.c2dm.intent.RECEIVE"
    const val ACTION_REGISTRATION = "com.google.android.c2dm.intent.REGISTRATION"
    const val PERMISSION_SEND = "com.google.android.c2dm.permission.SEND"
    const val PERMISSION_RECEIVE = "com.google.android.c2dm.permission.RECEIVE"
    const val MESSAGING_EVENT_ACTION = "com.google.firebase.MESSAGING_EVENT"
}
