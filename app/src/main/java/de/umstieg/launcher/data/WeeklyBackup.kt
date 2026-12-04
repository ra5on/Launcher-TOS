package de.umstieg.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import android.widget.Toast
import androidx.core.content.edit
import androidx.core.net.toUri
import de.umstieg.launcher.R
import de.umstieg.launcher.core.LauncherJson
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Opt-in, device-local permission. Never import the destination from a layout file. */
class WeeklyBackup(private val ctx: Context, private val scope: CoroutineScope, private val store: LauncherStore) {
    private val prefs = ctx.getSharedPreferences("weekly-backup", Context.MODE_PRIVATE)
    private val resolver = ctx.contentResolver
    private val mutex = Mutex()
    private val destination = MutableStateFlow(prefs.getString("tree", null)?.toUri())
    val folder = destination.asStateFlow()

    fun configure(tree: Uri?) = scope.launch(Dispatchers.IO) {
        mutex.withLock {
            val old = destination.value
            if (tree != null) {
                try {
                    resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                } catch (e: SecurityException) {
                    report(e)
                    return@withLock
                }
            }
            prefs.edit { clear(); putString("tree", tree?.toString()) }
            destination.value = tree
            if (old != null && old != tree) {
                runCatching { resolver.releasePersistableUriPermission(old, Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                    .onFailure { Log.w("TosBackup", "Permission already revoked") }
            }
            if (tree != null) saveIfDue()
        }
    }

    fun check() {
        if (destination.value == null) return
        scope.launch(Dispatchers.IO) { mutex.withLock { saveIfDue() } }
    }

    private suspend fun saveIfDue() {
        val tree = destination.value ?: return
        val now = System.currentTimeMillis()
        if (now < prefs.getLong("next", 0)) return
        val data = store.data.first()
        if (!data.initialized) return
        try {
            val bytes = LauncherJson.encode(data.copy(recentApps = emptyList(), recentQueries = emptyList())).encodeToByteArray()
            val dir = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            // Each run creates a new file. A failed write cannot truncate the previous backup.
            val file = DocumentsContract.createDocument(resolver, dir, "application/json", "LauncherTOS-${LocalDate.now()}.json")
                ?: throw IOException("No document")
            val output = resolver.openOutputStream(file, "w") ?: throw IOException("No output stream")
            output.use { it.write(bytes) }
            prefs.edit { putLong("next", now + 7 * DAY) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            prefs.edit { putLong("next", now + DAY) }
            report(e)
        }
    }

    private suspend fun report(e: Exception) {
        Log.w("TosBackup", "Backup failed: ${e.javaClass.simpleName}")
        withContext(Dispatchers.Main) {
            Toast.makeText(ctx, R.string.backup_weekly_failed, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val DAY = 86_400_000L
    }
}
