package com.example.sensus.presentation.auth

/**
 * Datos del registro que se conservan solo en memoria mientras la persona revisa los términos.
 * No incluye contraseñas.
 */
data class RegistrationDraft(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val acceptTerms: Boolean = false,
    val termsReviewed: Boolean = false
)

internal fun RegisterFormState.toDraft() = RegistrationDraft(
    name = name,
    email = email,
    phone = phone,
    acceptTerms = acceptTerms
)

internal fun RegistrationDraft?.toFormState(): RegisterFormState = if (this == null) {
    RegisterFormState()
} else {
    RegisterFormState(name = name, email = email, phone = phone, acceptTerms = acceptTerms)
}
