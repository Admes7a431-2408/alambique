package com.example.alambique.data.local

import android.net.Uri
import android.provider.DocumentsContract

object SafUriFormatter {
    fun formatReadablePath(treeUri: Uri?): String? {
        if (treeUri == null) return null
        return try {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            when {
                docId.startsWith("primary:") -> {
                    val relative = docId.removePrefix("primary:").trimStart('/')
                    if (relative.isEmpty()) "Almacenamiento interno" else "Almacenamiento interno/$relative"
                }

                docId.contains(":") -> {
                    val parts = docId.split(":", limit = 2)
                    val volume = parts[0]
                    val relative = parts.getOrNull(1).orEmpty().trimStart('/')
                    if (relative.isEmpty()) volume else "$volume/$relative"
                }

                else -> docId
            }
        } catch (_: Exception) {
            treeUri.lastPathSegment ?: treeUri.toString()
        }
    }
}
