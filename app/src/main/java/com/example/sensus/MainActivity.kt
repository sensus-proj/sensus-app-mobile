package com.example.sensus

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.example.sensus.domain.model.FriendInviteCodec
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.presentation.auth.PasswordResetLink
import com.example.sensus.presentation.common.FriendRequestNotifier
import com.example.sensus.presentation.common.LocalDeviceIntegrityChecker
import com.example.sensus.presentation.push.PushLaunchParser
import com.example.sensus.presentation.push.PushOpenRequests
import com.example.sensus.theme.SensusAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var pushOpenRequests: PushOpenRequests

    @Inject
    lateinit var deviceIntegrityChecker: DeviceIntegrityChecker

    private var deepLinkResetToken by mutableStateOf<String?>(null)
    private var deepLinkInviteUrl by mutableStateOf<String?>(null)

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        enableEdgeToEdge()

        val trustedIntent = sanitizeIncomingIntent(intent)
        deepLinkResetToken = parseResetToken(trustedIntent)
        deepLinkInviteUrl = parseFriendInviteUrl(trustedIntent)
        // FT-39: app cerrada o en segundo plano; el sistema abre la actividad con el bloque `data` como extras.
        if (savedInstanceState == null) handlePushIntent(trustedIntent)

        setContent {
            SensusAppTheme(window) {
                CompositionLocalProvider(LocalDeviceIntegrityChecker provides deviceIntegrityChecker) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainNavigation(
                            initialDeepLinkResetToken = deepLinkResetToken,
                            onResetTokenConsumed = { deepLinkResetToken = null },
                            initialDeepLinkInviteUrl = deepLinkInviteUrl,
                            onInviteUrlConsumed = { deepLinkInviteUrl = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val trustedIntent = sanitizeIncomingIntent(intent)
        setIntent(trustedIntent ?: Intent(Intent.ACTION_MAIN))
        val token = parseResetToken(trustedIntent)
        if (!token.isNullOrBlank()) {
            deepLinkResetToken = token
        }
        val inviteUrl = parseFriendInviteUrl(trustedIntent)
        if (!inviteUrl.isNullOrBlank()) {
            deepLinkInviteUrl = inviteUrl
        }
        handlePushIntent(trustedIntent)
    }

    private fun handlePushIntent(intent: Intent?) {
        PushLaunchParser.parse(intent)?.let(pushOpenRequests::submit)
        PushLaunchParser.consume(intent)
    }

    companion object {
        private const val UNTRUSTED_GRANT_FLAGS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        fun sanitizeIncomingIntent(intent: Intent?): Intent? {
            if (intent == null) return null
            if ((intent.flags and UNTRUSTED_GRANT_FLAGS) != 0) return null
            val action = intent.action
            val allowedAction = action == null || action == Intent.ACTION_MAIN || action == Intent.ACTION_VIEW
            return if (allowedAction) intent else null
        }

        fun parseResetToken(intent: Intent?): String? {
            val trusted = sanitizeIncomingIntent(intent) ?: return null
            return trusted.takeIf { it.action == Intent.ACTION_VIEW }?.dataString?.let(PasswordResetLink::parse)
        }

        fun parseFriendInviteUrl(intent: Intent?): String? {
            val raw = sanitizeIncomingIntent(intent)
                ?.takeIf { it.action == Intent.ACTION_VIEW }
                ?.dataString
                ?: return null
            return raw.takeIf {
                it == FriendRequestNotifier.OPEN_REQUESTS_URI || FriendInviteCodec.parseInvite(it) != null
            }
        }
    }
}
