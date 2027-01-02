package com.infrascroll.app.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Writes a temporary file first, so a crash halfway can't damage the saved file. */
internal fun File.writeSafely(text: String) {
    val temporary = File("$path.tmp")
    temporary.writeText(text)
    temporary.moveReplacing(this)
}

internal fun File.moveReplacing(to: File) {
    Files.move(toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
}
