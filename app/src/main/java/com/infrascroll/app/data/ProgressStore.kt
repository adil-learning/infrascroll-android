package com.infrascroll.app.data

import com.infrascroll.app.model.UserProgress
import java.io.File
import org.json.JSONException

/** Reads and writes the one progress file in the app's private storage. */
class ProgressStore(private val file: File) {

    fun read(): UserProgress {
        if (!file.exists()) return UserProgress()
        return try {
            val text = file.readText()
            ProgressJson.decode(text).also { keepOldVersion(ProgressJson.versionOf(text)) }
        } catch (_: JSONException) {
            // Keep the unreadable file for inspection instead of crashing on every start.
            file.moveReplacing(File(file.path + ".corrupt"))
            UserProgress()
        }
    }

    fun write(progress: UserProgress) = file.writeSafely(ProgressJson.encode(progress))

    /** The next save converts an older file, so keep the original as progress.json.v1 first. */
    private fun keepOldVersion(version: Int) {
        val copy = File(file.path + ".v$version")
        if (version >= ProgressJson.VERSION || copy.exists()) return
        val temporary = File(copy.path + ".tmp")
        file.copyTo(temporary, overwrite = true)
        temporary.moveReplacing(copy)
    }
}
