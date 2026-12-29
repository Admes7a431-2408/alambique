package com.example.alambique.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.edit

class OutputFolderPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getTreeUri(): Uri? {
        val raw = prefs.getString(KEY_OUTPUT_TREE_URI, null) ?: return null
        return raw.takeIf { it.isNotBlank() }?.let(Uri::parse)
    }

    fun saveTreeUri(uri: Uri) {
        prefs.edit {
            putString(KEY_OUTPUT_TREE_URI, uri.toString())
        }
    }

    fun clearTreeUri() {
        prefs.edit {
            remove(KEY_OUTPUT_TREE_URI)
        }
    }

    fun hasSeenSplitNotice(): Boolean = prefs.getBoolean(KEY_SPLIT_NOTICE_SEEN, false)

    fun markSplitNoticeSeen() {
        prefs.edit {
            putBoolean(KEY_SPLIT_NOTICE_SEEN, true)
        }
    }

    private companion object {
        const val PREFS_NAME = "alambique_prefs"
        const val KEY_OUTPUT_TREE_URI = "output_tree_uri"
        const val KEY_SPLIT_NOTICE_SEEN = "split_notice_seen"
    }
}
