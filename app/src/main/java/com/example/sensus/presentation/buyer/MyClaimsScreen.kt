package com.example.sensus.presentation.buyer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sensus.R
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.model.ClaimSummary
import com.example.sensus.presentation.common.ConfirmedClaimQr
import com.example.sensus.presentation.common.SecureScreenEffect
import com.example.sensus.presentation.common.SensitiveQrGate
import com.example.sensus.presentation.common.claimsErrorText
import com.example.sensus.presentation.common.currentDeviceAuthenticator
import com.example.sensus.theme.SensusBackground
import com.example.sensus.theme.SensusButtonShape
import com.example.sensus.theme.SensusCardBorder
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusRed
import com.example.sensus.theme.SensusRedBg
import com.example.sensus.theme.SensusSuccess
import com.example.sensus.theme.SensusSuccessBg
import com.example.sensus.theme.SensusSurface
import com.example.sensus.theme.SensusTextMuted
import com.example.sensus.theme.SensusTextPrimary
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.SensusVioletBg
import com.example.sensus.theme.SensusVioletInk
import com.example.sensus.theme.sensusTextButtonColors
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MY_CLAIMS_PADDING = 16
private const val MY_CLAIMS_SPACING = 12
private const val CLAIM_THUMB_DP = 58
private const val STATUS_PILL_CORNER_DP = 8
private val claimDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale("es", "MX"))

@Composable
fun MyClaimsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onClaimCancelled: () -> Unit = {},
    viewModel: MyClaimsViewModel = hiltViewModel()
) {
    SecureScreenEffect()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.processIntent(MyClaimsViewIntent.Load) }
    LaunchedEffect(viewModel) {
        viewModel.viewEffect.collect { effect ->
            if (effect is MyClaimsViewEffect.ClaimCancelled) onClaimCancelled()
        }
    }
    MyClaimsContent(state = state, onNavigateBack = onNavigateBack, onIntent = viewModel::processIntent, modifier = modifier)
}

@Composable
fun MyClaimsContent(
    state: MyClaimsViewState,
    onNavigateBack: () -> Unit,
    onIntent: (MyClaimsViewIntent) -> Unit,
    modifier: Modifier = Modifier,
    clock: Clock = Clock.systemUTC()
) {
    var pendingCancelClaimId by remember { mutableStateOf<String?>(null) }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = SensusBackground,
        topBar = { MyClaimsTopBar(onNavigateBack = onNavigateBack, onRefresh = { onIntent(MyClaimsViewIntent.Load) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = MY_CLAIMS_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(MY_CLAIMS_SPACING.dp)
        ) {
            MyClaimsStatusContent(state, onIntent)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(MY_CLAIMS_SPACING.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.claims, key = { it.claimId }) { claim ->
                    MyClaimCard(
                        claim = claim,
                        nowEpochMs = clock.millis(),
                        isCancelling = state.cancellingClaimId == claim.claimId,
                        onCancelClick = { pendingCancelClaimId = claim.claimId }
                    )
                }
            }
        }
    }
    pendingCancelClaimId?.let { claimId ->
        ConfirmCancelClaimDialog(
            onConfirm = {
                pendingCancelClaimId = null
                onIntent(MyClaimsViewIntent.Cancel(claimId))
            },
            onDismiss = { pendingCancelClaimId = null }
        )
    }
}

@Composable
private fun MyClaimsTopBar(onNavigateBack: () -> Unit, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.claims_back), tint = SensusTextPrimary)
            }
            Text(stringResource(R.string.my_claims_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
        }
        IconButton(onClick = onRefresh) {
            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.my_claims_refresh), tint = SensusVioletInk)
        }
    }
}

@Composable
private fun MyClaimsStatusContent(state: MyClaimsViewState, onIntent: (MyClaimsViewIntent) -> Unit) {
    if (state.loading) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SensusPurple)
        }
    }
    state.error?.let { error ->
        Text(claimsErrorText(error), color = SensusRed, fontSize = 13.sp)
        OutlinedButton(shape = SensusButtonShape, onClick = { onIntent(MyClaimsViewIntent.Load) }) {
            Text(stringResource(R.string.my_claims_retry))
        }
    }
    if (state.isEmpty) {
        Surface(shape = RoundedCornerShape(14.dp), color = SensusSurface, border = BorderStroke(1.dp, SensusCardBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.my_claims_empty), fontWeight = FontWeight.SemiBold, color = SensusTextPrimary)
                Text(stringResource(R.string.my_claims_empty_hint), fontSize = 13.sp, color = SensusTextSecondary)
            }
        }
    }
}

@Composable
private fun MyClaimCard(claim: ClaimSummary, nowEpochMs: Long, isCancelling: Boolean, onCancelClick: () -> Unit) {
    val active = claim.isActiveAt(nowEpochMs)
    var showQr by remember(claim.claimId) { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SensusSurface),
        border = BorderStroke(1.dp, if (active) SensusPurple else SensusCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("my_claim_${claim.claimId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MyClaimCardHeader(claim = claim, active = active)
            if (claim.items.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    claim.items.forEach { item ->
                        Text(
                            text = stringResource(R.string.claims_item_line, item.quantity, item.offerTitle ?: item.offerId),
                            fontSize = 13.sp,
                            color = SensusTextSecondary
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.claims_expiry, formatLocalExpiry(claim.expiresAtEpochMs)),
                fontSize = 12.sp,
                color = SensusTextMuted
            )
            if (active) {
                MyClaimActiveActions(
                    claim = claim,
                    showQr = showQr,
                    isCancelling = isCancelling,
                    onToggleQr = { showQr = !showQr },
                    onCancelClick = onCancelClick
                )
            }
        }
    }
}

@Composable
private fun MyClaimCardHeader(claim: ClaimSummary, active: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MyClaimThumbnail(imageUrl = claim.imageUrl, contentDescription = claim.offerTitle)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = claim.offerTitle ?: stringResource(R.string.my_claims_untitled),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = SensusTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            claim.storeName?.let { store ->
                Text(text = store, fontSize = 12.sp, color = SensusVioletInk, fontWeight = FontWeight.Medium)
            }
            val unitText = if (claim.totalUnits == 1) {
                stringResource(R.string.my_claims_single_unit)
            } else {
                stringResource(R.string.my_claims_multi_units, claim.totalUnits)
            }
            Text(text = unitText, fontSize = 12.sp, color = SensusTextSecondary)
        }
        ClaimStatusBadge(claim = claim, active = active)
    }
}

@Composable
private fun MyClaimThumbnail(imageUrl: String?, contentDescription: String?) {
    if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(CLAIM_THUMB_DP.dp).clip(RoundedCornerShape(10.dp)).background(SensusVioletBg)
        )
    } else {
        Box(
            modifier = Modifier.size(CLAIM_THUMB_DP.dp).clip(RoundedCornerShape(10.dp)).background(SensusVioletBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = SensusVioletInk, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun ClaimStatusBadge(claim: ClaimSummary, active: Boolean) {
    val (bg, fg) = when {
        active -> SensusVioletBg to SensusVioletInk
        claim.status == ClaimStatus.REDEEMED -> SensusSuccessBg to SensusSuccess
        claim.status == ClaimStatus.CANCELLED || claim.status == ClaimStatus.EXPIRED || claim.status == ClaimStatus.ACTIVE ->
            SensusRedBg to SensusRed
        else -> SensusVioletBg to SensusTextSecondary
    }
    Surface(color = bg, shape = RoundedCornerShape(STATUS_PILL_CORNER_DP.dp)) {
        Text(
            text = stringResource(claimStatusLabel(claim, active)),
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MyClaimActiveActions(claim: ClaimSummary, showQr: Boolean, isCancelling: Boolean, onToggleQr: () -> Unit, onCancelClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!claim.qrPayload.isNullOrBlank()) {
            OutlinedButton(
                shape = SensusButtonShape,
                onClick = onToggleQr,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (showQr) R.string.my_claims_hide_qr else R.string.my_claims_show_qr), fontSize = 12.sp)
            }
        }
        OutlinedButton(
            shape = SensusButtonShape,
            enabled = !isCancelling,
            onClick = onCancelClick,
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(if (isCancelling) R.string.claims_cancelling else R.string.claims_cancel_action), color = SensusRed, fontSize = 12.sp)
        }
    }
    if (showQr && !claim.qrPayload.isNullOrBlank()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SensitiveQrGate(unlockKey = claim.claimId, deviceAuthenticator = currentDeviceAuthenticator()) {
                ConfirmedClaimQr(claim.qrPayload)
            }
            claim.code?.let { Text(text = it, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SensusVioletInk) }
        }
    }
}

@Composable
private fun ConfirmCancelClaimDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.claims_cancel_dialog_title)) },
        text = { Text(stringResource(R.string.claims_cancel_dialog_body)) },
        confirmButton = {
            TextButton(colors = sensusTextButtonColors(), onClick = onConfirm) {
                Text(stringResource(R.string.claims_cancel_confirm), color = SensusRed)
            }
        },
        dismissButton = {
            TextButton(colors = sensusTextButtonColors(), onClick = onDismiss) {
                Text(stringResource(R.string.claims_cancel_keep))
            }
        }
    )
}

private fun formatLocalExpiry(epochMs: Long): String = claimDateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

internal fun claimStatusLabel(claim: ClaimSummary, active: Boolean): Int = when {
    active -> R.string.my_claims_status_active
    claim.status == ClaimStatus.ACTIVE || claim.status == ClaimStatus.EXPIRED -> R.string.my_claims_status_expired
    claim.status == ClaimStatus.REDEEMED -> R.string.my_claims_status_redeemed
    claim.status == ClaimStatus.CANCELLED -> R.string.my_claims_status_cancelled
    else -> R.string.my_claims_status_unknown
}
