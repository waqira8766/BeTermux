package com.termux.app.activities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class EditableDocumentTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test
    fun saveRejectsExternalChangesAndKeepsTheDiskVersion() {
        val source = temporary.newFile("notes.txt")
        source.writeText("original")
        val original = EditableDocument.read(source)
        source.writeText("changed by a shell")
        assertThrows(IOException::class.java) { EditableDocument.save(source, original, "draft") }
        assertEquals("changed by a shell", source.readText())
        assertEquals(listOf(source.name), source.parentFile!!.list()!!.toList())
    }

    @Test
    fun readsUtf8AndRejectsBinaryInput() {
        val source = temporary.newFile("notes.txt")
        source.writeText("資料")
        assertEquals("資料", EditableDocument.read(source))
        source.writeBytes(byteArrayOf(1, 0, 2))
        assertThrows(IOException::class.java) { EditableDocument.read(source) }
    }
}
