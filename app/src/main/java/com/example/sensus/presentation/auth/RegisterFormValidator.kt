package com.example.sensus.presentation.auth

import com.example.sensus.domain.model.PasswordPolicy
import com.example.sensus.presentation.common.ComposeUiModel

private const val MIN_NAME_LENGTH = 3
internal const val PHONE_DIGIT_LENGTH = 10
private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

@ComposeUiModel
internal data class RegisterFormState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val acceptTerms: Boolean = false
)

@ComposeUiModel
internal data class RegisterValidationErrors(
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null
) {
    val hasErrors: Boolean
        get() = listOf(nameError, emailError, phoneError, passwordError, confirmPasswordError, generalError).any { it != null }
}

internal fun validateRegistrationForm(form: RegisterFormState): RegisterValidationErrors = RegisterValidationErrors(
    nameError = if (form.name.trim().length < MIN_NAME_LENGTH) "Ingresa tu nombre completo (mínimo 3 letras)" else null,
    emailError = if (!EMAIL_REGEX.matches(form.email.trim())) "Ingresa un correo electrónico válido (ej. usuario@correo.com)" else null,
    phoneError = if (form.phone.filter(Char::isDigit).length != PHONE_DIGIT_LENGTH) {
        "El número celular debe tener exactamente 10 dígitos"
    } else {
        null
    },
    passwordError = if (PasswordPolicy.isValid(form.password)) null else PasswordPolicy.REQUIREMENTS_MESSAGE,
    confirmPasswordError = when {
        form.confirmPassword.isEmpty() -> "Confirma tu contraseña"
        form.confirmPassword != form.password -> "Las contraseñas no coinciden"
        else -> null
    },
    generalError = if (!form.acceptTerms) "Debes aceptar los Términos y Privacidad para continuar" else null
)
