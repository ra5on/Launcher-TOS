package de.umstieg.launcher.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import de.umstieg.launcher.core.LauncherData
import de.umstieg.launcher.core.LauncherJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** DataStore-Serializer auf kotlinx-serialization-JSON (Layout + Einstellungen). */
object LauncherDataSerializer : Serializer<LauncherData> {
    override val defaultValue: LauncherData = LauncherData()

    override suspend fun readFrom(input: InputStream): LauncherData = try {
        LauncherJson.decode(input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Layout-Datei beschädigt", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("Layout-Datei beschädigt", e)
    }

    override suspend fun writeTo(t: LauncherData, output: OutputStream) {
        withContext(Dispatchers.IO) { output.write(LauncherJson.encode(t).encodeToByteArray()) }
    }
}

/** Einziger DataStore des Prozesses (Homescreen und Einstellungen teilen ihn). */
class LauncherStore(context: Context, scope: CoroutineScope) {
    private val app = context.applicationContext
    private val primary = File(app.filesDir, "datastore/launcher.json")
    private val backup = LayoutBackup(File(primary.parentFile, "launcher.json.bak"))
    private val store: DataStore<LauncherData> = DataStoreFactory.create(
        serializer = LauncherDataSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler {
            android.util.Log.w("LauncherStore", "Invalid layout. Trying local backup.")
            val restored = backup.restore()
            val message = if (restored != null) de.umstieg.launcher.R.string.backup_recovered
                else de.umstieg.launcher.R.string.backup_missing
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(context.applicationContext, message, android.widget.Toast.LENGTH_LONG).show()
            }
            restored ?: LauncherData()
        },
        scope = scope,
        produceFile = { primary },
    )

    val data: Flow<LauncherData> = store.data

    suspend fun update(transform: (LauncherData) -> LauncherData): LauncherData = store.updateData { previous ->
        val next = transform(previous)
        if (previous != next) withContext(Dispatchers.IO) {
            try {
                backup.save(if (primary.exists()) previous else next)
            } catch (e: java.io.IOException) {
                android.util.Log.w("LauncherStore", "Local backup failed", e)
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(app, de.umstieg.launcher.R.string.backup_export_failed,
                        android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
        next
    }
}

/** Serialized by DataStore's update transaction. A broken primary never overwrites the backup. */
internal class LayoutBackup(private val file: File) {
    fun save(data: LauncherData) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.outputStream().use {
            it.write(LauncherJson.encode(data.copy(recentQueries = emptyList(), recentApps = emptyList())).encodeToByteArray())
            it.fd.sync()
        }
        java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
    }

    fun restore(): LauncherData? {
        if (!file.exists()) return null
        return try {
            LauncherJson.decode(file.readText())
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
