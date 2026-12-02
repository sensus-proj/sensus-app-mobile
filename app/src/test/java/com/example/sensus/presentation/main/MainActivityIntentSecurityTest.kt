package com.example.sensus.presentation.main

import android.content.Intent
import com.example.sensus.MainActivity
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityIntentSecurityTest {

    @Test
    fun sanitizeIncomingIntent_rejectsUriGrantFlagsAndUnexpectedActions() {
        val withReadGrant = mockk<Intent> {
            every { flags } returns Intent.FLAG_GRANT_READ_URI_PERMISSION
            every { action } returns Intent.ACTION_VIEW
        }
        assertNull(MainActivity.sanitizeIncomingIntent(withReadGrant))

        val withSendAction = mockk<Intent> {
            every { flags } returns 0
            every { action } returns Intent.ACTION_SEND
        }
        assertNull(MainActivity.sanitizeIncomingIntent(withSendAction))
    }

    @Test
    fun sanitizeIncomingIntent_acceptsMainAndViewWithoutGrantFlags_andParsesValidLinks() {
        val validReset = mockk<Intent> {
            every { flags } returns 0
            every { action } returns Intent.ACTION_VIEW
            every { dataString } returns "https://rodnix.com.mx/sensus/reset?token=abc12345"
        }
        assertNotNull(MainActivity.sanitizeIncomingIntent(validReset))
        assertEquals("abc12345", MainActivity.parseResetToken(validReset))

        val validInvite = mockk<Intent> {
            every { flags } returns 0
            every { action } returns Intent.ACTION_VIEW
            every { dataString } returns "https://rodnix.com.mx/sensus?code=SNS-FRIEND1"
        }
        assertEquals("https://rodnix.com.mx/sensus?code=SNS-FRIEND1", MainActivity.parseFriendInviteUrl(validInvite))
    }
}
