package com.example.sensus.presentation.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationDraftTest {

    @Test
    fun draft_keepsTheFormDataButNeverThePasswords() {
        val form = RegisterFormState(
            name = "Ana López",
            email = "ana@example.com",
            phone = "5500000000",
            password = "Secreta1",
            confirmPassword = "Secreta1",
            acceptTerms = true
        )

        val draft = form.toDraft()
        val restored = draft.toFormState()

        assertEquals(RegistrationDraft("Ana López", "ana@example.com", "5500000000", acceptTerms = true), draft)
        assertFalse(draft.toString().contains("Secreta1"))
        assertEquals(form.copy(password = "", confirmPassword = ""), restored)
        assertFalse(draft.termsReviewed)
        assertTrue(restored.acceptTerms)
    }

    @Test
    fun missingDraft_startsWithAnEmptyForm() {
        val draft: RegistrationDraft? = null

        assertEquals(RegisterFormState(), draft.toFormState())
    }
}
