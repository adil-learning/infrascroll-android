package com.infrascroll.app.data

import com.infrascroll.app.model.UserProgress
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
            moveReplacing(file, File(file.path + ".corrupt"))
            UserProgress()
        }
    }

    /** Writes a temporary file first, so a crash halfway can't damage the saved progress. */
    fun write(progress: UserProgress) {
        val temporary = File(file.path + ".tmp")
        temporary.writeText(ProgressJson.encode(progress))
        moveReplacing(temporary, file)
    }

    /** The next save converts an older file, so keep the original as progress.json.v1 first. */
    private fun keepOldVersion(version: Int) {
        val copy = File(file.path + ".v$version")
        if (version >= ProgressJson.VERSION || copy.exists()) return
        val temporary = File(copy.path + ".tmp")
        file.copyTo(temporary, overwrite = true)
        moveReplacing(temporary, copy)
    }

    private fun moveReplacing(from: File, to: File) {
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
