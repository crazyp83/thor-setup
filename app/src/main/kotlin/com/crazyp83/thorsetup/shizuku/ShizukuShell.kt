package com.crazyp83.thorsetup.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Parcel
import com.crazyp83.thorsetup.BuildConfig
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class ShellOutput(val code: Int, val text: String) {
    val ok: Boolean get() = code == 0
}

class ShizukuShell(context: Context) {
    private val appContext = context.applicationContext
    private val binder = AtomicReference<IBinder?>(null)
    private val args = Shizuku.UserServiceArgs(
        ComponentName(BuildConfig.APPLICATION_ID, ShellUserService::class.java.name),
    )
        .daemon(false)
        .processNameSuffix("shell")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)
        .tag("thorsetup")

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            binder.set(service)
            pending?.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            binder.set(null)
        }
    }

    @Volatile
    private var pending: CountDownLatch? = null

    fun installed(): Boolean = runCatching { Shizuku.pingBinder() && !Shizuku.isPreV11() }.getOrDefault(false)

    fun granted(): Boolean = installed() &&
        runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)

    fun uid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    fun requestPermission(code: Int) {
        if (!installed() || granted()) return
        runCatching { Shizuku.requestPermission(code) }
    }

    fun ensureBound(): String? {
        if (!granted()) return "Shizuku is not running or this app does not have permission."
        if (binder.get()?.isBinderAlive == true) return null
        val latch = CountDownLatch(1)
        pending = latch
        val bound = runCatching { Shizuku.bindUserService(args, connection) }.isSuccess
        if (!bound) return "Shizuku did not accept the user service."
        if (!latch.await(15, TimeUnit.SECONDS) || binder.get() == null) {
            return "Shizuku did not connect the user service."
        }
        return null
    }

    fun exec(command: List<String>): ShellOutput {
        val alive = binder.get()?.takeIf { it.isBinderAlive }
            ?: return ShellOutput(1, "Shizuku user service is not connected")
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInt(command.size)
            command.forEach { data.writeString(it) }
            val sent = alive.transact(ShellUserService.EXEC, data, reply, 0)
            if (!sent) return ShellOutput(1, "binder transaction failed")
            val code = reply.readInt()
            val text = reply.readString().orEmpty()
            ShellOutput(code, text.trim())
        } catch (error: Exception) {
            ShellOutput(1, error.message ?: "binder error")
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    fun unbind() {
        val alive = binder.getAndSet(null) ?: return
        runCatching {
            val data = Parcel.obtain()
            alive.transact(ShellUserService.DESTROY, data, null, IBinder.FLAG_ONEWAY)
            data.recycle()
        }
        runCatching { Shizuku.unbindUserService(args, connection, true) }
    }
}
