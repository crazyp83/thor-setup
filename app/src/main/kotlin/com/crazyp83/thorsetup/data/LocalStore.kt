package com.crazyp83.thorsetup.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.crazyp83.thorsetup.logic.StoragePaths

class LocalStore(context: Context) {
    private val prefs: SharedPreferences = open(context)
    val encrypted: Boolean = prefs.javaClass.name.contains("Encrypted", ignoreCase = true)

    var storageRoot: String
        get() = prefs.getString(KEY_ROOT, StoragePaths.DEFAULT_ROOT) ?: StoragePaths.DEFAULT_ROOT
        set(value) = prefs.edit().putString(KEY_ROOT, value.trim()).apply()

    var azaharDir: String
        get() = prefs.getString(KEY_AZAHAR, "") ?: ""
        set(value) = prefs.edit().putString(KEY_AZAHAR, value.trim()).apply()

    var serverBase: String
        get() = prefs.getString(KEY_BASE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_BASE, value.trim()).apply()

    var serverUser: String
        get() = prefs.getString(KEY_USER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER, value.trim()).apply()

    var serverPassword: String
        get() = prefs.getString(KEY_PASS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PASS, value).apply()

    var serverMode: String
        get() = prefs.getString(KEY_MODE, MODE_FOLDER) ?: MODE_FOLDER
        set(value) = prefs.edit().putString(KEY_MODE, value).apply()

    var syncthingId: String
        get() = prefs.getString(KEY_SYNC_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SYNC_ID, value.trim()).apply()

    var syncthingAddress: String
        get() = prefs.getString(KEY_SYNC_ADDR, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SYNC_ADDR, value.trim()).apply()

    var adrenoOverride: String
        get() = prefs.getString(KEY_ADRENO, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ADRENO, value.trim()).apply()

    private fun open(context: Context): SharedPreferences {
        return try {
            val key = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                "thor_setup_private",
                key,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            context.getSharedPreferences("thor_setup_private_plain", Context.MODE_PRIVATE)
        }
    }

    companion object {
        const val MODE_FOLDER = "folder"
        const val MODE_ROMM = "romm"
        private const val KEY_ROOT = "storage_root"
        private const val KEY_AZAHAR = "azahar_dir"
        private const val KEY_BASE = "server_base"
        private const val KEY_USER = "server_user"
        private const val KEY_PASS = "server_password"
        private const val KEY_MODE = "server_mode"
        private const val KEY_SYNC_ID = "syncthing_id"
        private const val KEY_SYNC_ADDR = "syncthing_address"
        private const val KEY_ADRENO = "adreno"
    }
}
