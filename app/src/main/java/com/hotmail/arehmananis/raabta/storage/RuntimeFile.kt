package com.hotmail.arehmananis.raabta.storage

import android.content.Context
import androidx.datastore.dataStoreFile
import java.io.File

private const val RUNTIME_FILE = "runtime.json"

/**
 * Runtime state lives in device-protected storage so an overdue namaz unmute can run before the first unlock
 * after a reboot. Older installs kept it in credential storage; it moves across once, the first time it is
 * readable (before the first unlock it looks absent, so nothing is moved then).
 */
fun deviceProtectedRuntimeFile(context: Context): File {
    // Not dataStoreFile(): it resolves against applicationContext, which is credential storage again.
    val target = File(context.createDeviceProtectedStorageContext().filesDir, "datastore/$RUNTIME_FILE")
    val legacy = context.dataStoreFile(RUNTIME_FILE)
    if (!target.exists() && legacy.exists()) move(legacy, target)
    return target
}

// Credential and device storage are separately encrypted, so a rename across them can fail; copy, then delete.
private fun move(from: File, to: File) {
    from.copyTo(to)
    from.delete()
}
