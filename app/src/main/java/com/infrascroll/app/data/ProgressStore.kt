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
            ProgressJson.decode(file.readText())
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

    private fun moveReplacing(from: File, to: File) {
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
