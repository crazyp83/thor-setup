package com.crazyp83.thorsetup.shizuku

import android.os.Binder
import android.os.Parcel
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs in Shizuku's shell (or root) process. Transaction 16777115 is the
 * destroy code Shizuku documents for a user service.
 */
class ShellUserService : Binder() {
    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        when (code) {
            EXEC -> {
                val count = data.readInt().coerceIn(0, 32)
                val args = Array(count) { data.readString().orEmpty() }
                val result = run(args)
                reply?.writeInt(result.first)
                reply?.writeString(result.second)
                return true
            }
            DESTROY -> exitProcess(0)
        }
        return super.onTransact(code, data, reply, flags)
    }

    private fun run(args: Array<String>): Pair<Int, String> {
        if (args.isEmpty() || args.any { it.isEmpty() || it.contains('\u0000') || it.contains('\n') }) {
            return 1 to "rejected command"
        }
        return try {
            val process = ProcessBuilder(args.toList()).redirectErrorStream(true).start()
            val output = StringBuilder()
            val reader = Thread {
                process.inputStream.bufferedReader().use { stream ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        if (output.length < 200_000) output.append(buffer, 0, count)
                    }
                }
            }
            reader.start()
            val finished = process.waitFor(180, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                reader.join(2_000)
                return 124 to "timed out"
            }
            reader.join(5_000)
            process.exitValue() to output.toString()
        } catch (error: Exception) {
            1 to (error.message ?: "command failed")
        }
    }

    companion object {
        const val EXEC = 1
        const val DESTROY = 16777115
    }
}
