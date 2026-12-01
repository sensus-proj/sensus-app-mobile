package com.example.sensus.domain.model

private const val MIN_PASSWORD_LENGTH = 8

data class UserProfile(
    val id: String = "",
    val nombreCompleto: String,
    val correo: String,
    val fotoPerfilUrl: String? = null,
    val roles: List<String> = listOf("Consumidor")
)

object PasswordPolicy {
    const val REQUIREMENTS_MESSAGE =
        "La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número."

    // Mismos rangos que valida el servidor: A-Z, a-z y 0-9.
    fun isValid(password: String): Boolean {
        if (password.length < MIN_PASSWORD_LENGTH) return false
        val hasUpper = password.any { it in 'A'..'Z' }
        val hasLower = password.any { it in 'a'..'z' }
        val hasDigit = password.any { it in '0'..'9' }
        return hasUpper && hasLower && hasDigit
    }
}
