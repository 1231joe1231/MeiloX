package com.ljyh.mei.mix

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.ByteArrayOutputStream

internal object MixStore {
    private val lock = Mutex()
    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "mixed-playlists.json"))

    fun decode(input: InputStream): MixLibrary {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(bytes.size() + n <= MixLibrary.LIMIT)
            bytes.write(buffer, 0, n)
        }
        return MixLibrary.parse(bytes.toByteArray())
    }

    private fun load(file: AtomicFile): MixLibrary =
        if (file.baseFile.exists() || File(file.baseFile.path + ".bak").exists())
            file.openRead().use(::decode) else MixLibrary(emptyList())

    suspend fun read(context: Context) = withContext(Dispatchers.IO) { lock.withLock { load(file(context)) } }

    suspend fun edit(context: Context, change: (MixLibrary) -> MixLibrary) = withContext(Dispatchers.IO) {
        lock.withLock {
            val file = file(context)
            val next = change(load(file))
            val data = next.bytes()
            val out = file.startWrite()
            try {
                out.write(data)
                file.finishWrite(out)
            } catch (error: Throwable) {
                file.failWrite(out)
                throw error
            }
            check(file.readFully().contentEquals(data))
            next
        }
    }
}
