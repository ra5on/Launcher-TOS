package de.umstieg.launcher

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import de.umstieg.launcher.data.LauncherStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BackupTest {
    @Test fun damagedPrimaryRestoresLastGoodLayoutWithoutHistory() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = java.nio.file.Files.createTempDirectory(base.cacheDir.toPath(), "restore").toFile()
        val context = object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = dir
        }
        val first = Job()
        val second = Job()
        try {
            val store = LauncherStore(context, CoroutineScope(Dispatchers.IO + first))
            store.update { it.copy(initialized = true, recentQueries = listOf("private"),
                settings = it.settings.copy(glassTint = 27)) }
            store.update { it.copy(settings = it.settings.copy(glassTint = 73)) }
            first.cancelAndJoin()
            dir.resolve("datastore/launcher.json").writeText("{")
            val restored = LauncherStore(context, CoroutineScope(Dispatchers.IO + second)).data.first()
            assertTrue(restored.initialized)
            assertEquals(27, restored.settings.glassTint)
            assertTrue(restored.recentQueries.isEmpty())
        } finally {
            first.cancelAndJoin()
            second.cancelAndJoin()
            dir.deleteRecursively()
        }
    }
}
