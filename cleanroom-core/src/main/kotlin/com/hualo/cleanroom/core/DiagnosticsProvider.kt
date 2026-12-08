package com.hualo.cleanroom.core

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

class DiagnosticsProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        require(uri.lastPathSegment == "registrations") { "unknown diagnostics path" }
        val context = context ?: error("no context")
        val cursor = MatrixCursor(arrayOf("timestamp", "package"))
        RegistrationLedger.snapshot(context).forEach { line ->
            val parts = line.split('|', limit = 2)
            cursor.addRow(arrayOf(parts.getOrNull(0), parts.getOrNull(1)))
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.hualo.registrations"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
