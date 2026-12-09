package com.termux.app.activities

import android.util.AtomicFile
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal object EditorDrafts {
    data class Draft(val base: String, val text: String)

    private val worker = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }
    private val pending = HashMap<String, Pair<Any, ScheduledFuture<*>>>()

    private fun draftPath(directory: File, file: File): File {
        val key = MessageDigest.getInstance("SHA-256").digest(file.absolutePath.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return File(directory, key)
    }

    fun read(directory: File, file: File): Draft? {
        val path = draftPath(directory, file)
        return try {
            val data = JSONObject(AtomicFile(path).openRead().bufferedReader().use { it.readText() })
            Draft(data.getString("base"), data.getString("text"))
        } catch (_: java.io.FileNotFoundException) {
            null
        } catch (error: Exception) {
            Log.w("EditorDrafts", "Could not recover editor draft", error)
            null
        }
    }

    @Synchronized
    fun schedule(directory: File, file: File, draft: Draft?) {
        val path = draftPath(directory, file)
        pending.remove(path.path)?.second?.cancel(false)
        val token = Any()
        val job = worker.schedule({
            synchronized(this) {
                if (pending[path.path]?.first !== token) return@schedule
                pending.remove(path.path)
            }
            try {
                val atomic = AtomicFile(path)
                if (draft == null) {
                    atomic.delete()
                } else {
                    directory.mkdirs()
                    val output = atomic.startWrite()
                    try {
                        output.write(JSONObject().put("base", draft.base).put("text", draft.text).toString().toByteArray())
                        atomic.finishWrite(output)
                    } catch (error: Exception) {
                        atomic.failWrite(output)
                        throw error
                    }
                    directory.listFiles()?.filter { it.name.length == 64 }
                        ?.sortedByDescending { it.lastModified() }?.drop(16)?.forEach { AtomicFile(it).delete() }
                }
            } catch (error: Exception) {
                Log.w("EditorDrafts", "Could not save editor draft", error)
            }
        }, if (draft == null) 0L else 400L, TimeUnit.MILLISECONDS)
        pending[path.path] = token to job
    }
}
