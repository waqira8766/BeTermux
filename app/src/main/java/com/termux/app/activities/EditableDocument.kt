package com.termux.app.activities

import android.system.Os
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

internal object EditableDocument {
    const val MAX_BYTES = 512 * 1024

    fun read(file: File): String {
        val bytes = file.inputStream().use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_BYTES) throw IOException("File exceeds the editor size limit")
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        if (bytes.any { it == 0.toByte() }) throw IOException("The file contains binary data")
        return Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
    }

    fun save(file: File, original: String, updated: String) {
        val target = file.canonicalFile
        val bytes = updated.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_BYTES) throw IOException("File exceeds the editor size limit")
        val temporary = File.createTempFile(".betermux-edit-", ".tmp", target.parentFile)
        try {
            temporary.outputStream().use {
                it.write(bytes)
                it.fd.sync()
            }
            val metadata = Os.stat(target.path)
            if (metadata.st_nlink > 1) throw IOException("Use a terminal editor for hard-linked files")
            Os.chmod(temporary.path, metadata.st_mode and 0x1ff)
            if (file.canonicalFile != target || read(target) != original || Os.stat(target.path).st_ino != metadata.st_ino) {
                throw IOException("The file changed on disk. Reopen it before saving")
            }
            Os.rename(temporary.path, target.path)
        } finally {
            temporary.delete()
        }
    }
}
