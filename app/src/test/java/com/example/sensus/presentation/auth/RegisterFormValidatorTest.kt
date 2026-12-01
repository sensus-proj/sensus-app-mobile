package com.example.sensus.presentation.auth

import com.example.sensus.domain.model.PasswordPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterFormValidatorTest {

    private val validForm = RegisterFormState(
        name = "Ana López",
        email = "ana@example.com",
        phone = "5500000000",
        password = "Secreta1",
        confirmPassword = "Secreta1",
        acceptTerms = true
    )

    @Test
    fun validForm_hasNoErrors() {
        assertFalse(validateRegistrationForm(validForm).hasErrors)
    }

    @Test
    fun password_isRejectedInTheForm_whenItDoesNotMeetThePolicy() {
        val weakPasswords = listOf("abc123", "Corta1a", "sinmayuscula1", "SINMINUSCULA1", "SinNumeros")

        weakPasswords.forEach { password ->
            val errors = validateRegistrationForm(validForm.copy(password = password, confirmPassword = password))

            assertEquals(
                "Contraseña: $password",
                "La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número.",
                errors.passwordError
            )
            assertNull(errors.confirmPasswordError)
            assertTrue(errors.hasErrors)
        }
    }

    @Test
    fun passwordPolicy_onlyCountsTheCharactersAcceptedByTheServer() {
        assertFalse("Ñ no cuenta como mayúscula A-Z", PasswordPolicy.isValid("Ñandu1234"))
        assertFalse("ñ no cuenta como minúscula a-z", PasswordPolicy.isValid("ABCDñ1234"))
        assertFalse("٣ no cuenta como número 0-9", PasswordPolicy.isValid("Abcdefg٣"))
        assertTrue("Se permiten otros caracteres si cumple la regla", PasswordPolicy.isValid("Añejo1234"))
    }

    @Test
    fun confirmation_mustBePresentAndMatch() {
        assertEquals("Confirma tu contraseña", validateRegistrationForm(validForm.copy(confirmPassword = "")).confirmPasswordError)
        assertEquals(
            "Las contraseñas no coinciden",
            validateRegistrationForm(validForm.copy(confirmPassword = "Distinta1")).confirmPasswordError
        )
    }

    @Test
    fun termsAcceptance_startsUnchecked_andBlocksTheForm() {
        val initialAcceptance = RegisterFormState().acceptTerms

        assertFalse(initialAcceptance)
        assertEquals(
            "Debes aceptar los Términos y Privacidad para continuar",
            validateRegistrationForm(validForm.copy(acceptTerms = initialAcceptance)).generalError
        )
    }

    @Test
    fun remainingFields_keepTheirValidation() {
        assertNotNull(validateRegistrationForm(validForm.copy(name = "Al")).nameError)
        assertNotNull(validateRegistrationForm(validForm.copy(email = "correo-invalido")).emailError)
        assertNotNull(validateRegistrationForm(validForm.copy(phone = "550000000")).phoneError)
        assertNotNull(validateRegistrationForm(validForm.copy(acceptTerms = false)).generalError)
    }
}
