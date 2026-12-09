package com.termux.app.activities

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal class EditorDocumentState {
    var original by mutableStateOf("")
    var text by mutableStateOf("")
    var loaded by mutableStateOf(false)
    var saving by mutableStateOf(false)
    var loadError by mutableStateOf<String?>(null)
}

@Composable
internal fun rememberEditorDocument(file: File): EditorDocumentState {
    val context = LocalContext.current
    val document = remember(file) { EditorDocumentState() }
    LaunchedEffect(file) {
        try {
            val (onDisk, draft) = withContext(Dispatchers.IO) {
                EditableDocument.read(file) to EditorDrafts.read(File(context.filesDir, "editor-drafts"), file)
            }
            document.original = draft?.base ?: onDisk
            document.text = draft?.text ?: onDisk
            document.loaded = true
            if (draft != null && onDisk != document.original) {
                Toast.makeText(context, "Draft restored. The file changed on disk.", Toast.LENGTH_LONG).show()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            document.loadError = error.message ?: "Unable to read the file"
        }
    }
    return document
}

@Composable
internal fun editorSaveAction(file: File, document: EditorDocumentState, onSaved: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val directory = remember(context) { File(context.filesDir, "editor-drafts") }
    return {
        if (!document.saving) {
            val snapshot = document.text
            val original = document.original
            document.saving = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        EditableDocument.save(file, original, snapshot)
                    }
                    document.original = snapshot
                    EditorDrafts.schedule(directory, file,
                        if (document.text == snapshot) null else EditorDrafts.Draft(snapshot, document.text))
                    onSaved()
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Toast.makeText(context, "Save error: ${error.message}", Toast.LENGTH_LONG).show()
                } finally {
                    document.saving = false
                }
            }
        }
    }
}

@Composable
internal fun EditorLoading(document: EditorDocumentState, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(document.loadError ?: "Opening file…")
            TextButton(onClick = onClose) { Text("Back") }
        }
    }
}

@Composable
internal fun EditorReplaceDialog(text: String, onReplace: (String) -> Unit, onDismiss: () -> Unit) {
    var find by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    val matches = remember(text, find) {
        if (find.isEmpty()) 0 else text.splitToSequence(find).count() - 1
    }
    val fits = text.length.toLong() + matches.toLong() * (replacement.length - find.length) <= EditableDocument.MAX_BYTES
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Find and replace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(find, { find = it }, label = { Text("Find") }, singleLine = true)
                OutlinedTextField(replacement, { replacement = it }, label = { Text("Replace with") }, singleLine = true)
                Text("$matches matches")
            }
        },
        confirmButton = {
            TextButton(enabled = matches > 0 && fits, onClick = {
                onReplace(text.replace(find, replacement))
                onDismiss()
            }) { Text("Replace all") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
