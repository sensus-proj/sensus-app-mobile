package com.example.sensus.domain.security

enum class IntegritySignal {
    DEBUGGABLE_RELEASE,
    DEBUGGER_ATTACHED,
    TEST_KEYS,
    ROOT_BINARY,
    HOOKING_FRAMEWORK,
    EMULATOR_IN_RELEASE,
    PLAY_INTEGRITY_FAILED
}

sealed interface DeviceIntegrityResult {
    data object Trusted : DeviceIntegrityResult
    data class Compromised(val signals: Set<IntegritySignal>) : DeviceIntegrityResult
}

fun interface DeviceIntegrityChecker {
    suspend fun verify(): DeviceIntegrityResult
}

/**
 * Gancho para conectar Google Play Integrity API una vez aprovisionado `cloudProjectNumber` y
 * el endpoint verificador en backend (`G-08`). Devuelve `null` cuando aún no está aprovisionado,
 * `true` si el veredicto es íntegro y `false` si falla la atestación.
 */
fun interface PlayIntegrityTokenProvider {
    suspend fun requestVerdict(): Boolean?
}

fun DeviceIntegrityResult.userFacingErrorMessage(): String? = when (this) {
    DeviceIntegrityResult.Trusted -> null
    is DeviceIntegrityResult.Compromised ->
        "Por seguridad, esta acción no está disponible en dispositivos con integridad comprometida o modificada."
}
