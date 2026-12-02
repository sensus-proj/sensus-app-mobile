package com.example.sensus.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Debug
import com.example.sensus.BuildConfig
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.domain.security.DeviceIntegrityResult
import com.example.sensus.domain.security.IntegritySignal
import com.example.sensus.domain.security.PlayIntegrityTokenProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Verificador de integridad y anti-tampering del dispositivo (`G-08`).
 * Evalúa señales locales de root, hooking, depuración en release, test-keys y emulador en release,
 * e integra el gancho para Google Play Integrity API cuando esté aprovisionado.
 */
class AndroidDeviceIntegrityChecker(
    private val context: Context,
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
    private val playIntegrityProvider: PlayIntegrityTokenProvider? = null,
    private val isDebuggerAttached: () -> Boolean = { Debug.isDebuggerConnected() || Debug.waitingForDebugger() }
) : DeviceIntegrityChecker {

    override suspend fun verify(): DeviceIntegrityResult = withContext(Dispatchers.IO) {
        val signals = buildSet {
            if (!isDebugBuild) {
                addAll(collectReleaseSignals())
            }
            if (hasRootIndicators()) add(IntegritySignal.ROOT_BINARY)
            if (hasHookingFramework()) add(IntegritySignal.HOOKING_FRAMEWORK)
        }
        val playVerdict = playIntegrityProvider?.requestVerdict()
        val allSignals = if (playVerdict == false) signals + IntegritySignal.PLAY_INTEGRITY_FAILED else signals
        if (allSignals.isEmpty()) DeviceIntegrityResult.Trusted else DeviceIntegrityResult.Compromised(allSignals)
    }

    private fun collectReleaseSignals(): Set<IntegritySignal> = buildSet {
        if (isFlagDebuggable()) add(IntegritySignal.DEBUGGABLE_RELEASE)
        if (isDebuggerAttached()) add(IntegritySignal.DEBUGGER_ATTACHED)
        if (hasTestKeys()) add(IntegritySignal.TEST_KEYS)
        if (isProbablyEmulator()) add(IntegritySignal.EMULATOR_IN_RELEASE)
    }

    private fun isFlagDebuggable(): Boolean = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun hasTestKeys(): Boolean = Build.TAGS?.contains("test-keys", ignoreCase = true) == true

    private fun hasRootIndicators(): Boolean = ROOT_PATHS.any { path ->
        try {
            File(path).exists()
        } catch (_: SecurityException) {
            false
        }
    }

    private fun hasHookingFramework(): Boolean {
        val classDetected = HOOKING_CLASSES.any { className ->
            try {
                Class.forName(className, false, AndroidDeviceIntegrityChecker::class.java.classLoader)
                true
            } catch (_: ClassNotFoundException) {
                false
            } catch (_: LinkageError) {
                true
            }
        }
        return classDetected || hasHookingMaps()
    }

    private fun hasHookingMaps(): Boolean = try {
        val mapsFile = File(PROC_SELF_MAPS)
        if (!mapsFile.canRead()) {
            false
        } else {
            mapsFile.useLines { lines ->
                lines.any { line -> HOOKING_LIBRARIES.any { lib -> line.contains(lib, ignoreCase = true) } }
            }
        }
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun isProbablyEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            model.contains("google_sdk") ||
            model.contains("Emulator") ||
            model.contains("Android SDK built for x86") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            product.contains("sdk_gphone")
    }

    companion object {
        private const val PROC_SELF_MAPS = "/proc/self/maps"
        private val ROOT_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/system/app/Superuser.apk",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/data/local/su",
            "/sbin/.magisk",
            "/data/adb/magisk"
        )
        private val HOOKING_CLASSES = listOf(
            "de.robv.android.xposed.XposedBridge",
            "com.saurik.substrate.MS"
        )
        private val HOOKING_LIBRARIES = listOf(
            "frida",
            "xposed",
            "substrate"
        )
    }
}
