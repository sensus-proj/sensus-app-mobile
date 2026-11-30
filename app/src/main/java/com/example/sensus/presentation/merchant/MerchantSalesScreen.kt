package com.example.sensus.presentation.merchant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sensus.R
import com.example.sensus.domain.model.ClaimItemSummary
import com.example.sensus.domain.model.ClaimRedemption
import com.example.sensus.presentation.common.QrScannerDialog
import com.example.sensus.presentation.common.SecureScreenEffect
import com.example.sensus.presentation.common.claimsErrorText
import com.example.sensus.theme.BrandOrange
import com.example.sensus.theme.BrandOrangeDark
import com.example.sensus.theme.SensusBackground
import com.example.sensus.theme.SensusButtonShape
import com.example.sensus.theme.SensusCardBorder
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusRed
import com.example.sensus.theme.SensusRedBg
import com.example.sensus.theme.SensusSuccess
import com.example.sensus.theme.SensusSuccessBg
import com.example.sensus.theme.SensusTextPrimary
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.SensusVioletBg
import com.example.sensus.theme.SensusVioletInk
import com.example.sensus.theme.sensusOutlinedButtonColors
import com.example.sensus.theme.sensusOutlinedTextFieldColors
import java.time.Instant
import java.util.Locale

private const val SCAN_ICON_ALPHA = 0.2f
private const val SCAN_SUBTITLE_ALPHA = 0.85f
private const val SINGLE_ITEM_THUMB_DP = 60
private const val MULTI_ITEM_THUMB_DP = 40

@Composable
fun MerchantSalesScreen(modifier: Modifier = Modifier, onNavigateBack: (() -> Unit)? = null, onClaimRedeemed: (() -> Unit)? = null) {
    SecureScreenEffect()
    val viewModel: MerchantSalesViewModel = hiltViewModel()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val redeemedId = state.result?.claimId
    androidx.compose.runtime.LaunchedEffect(redeemedId) {
        if (redeemedId != null) onClaimRedeemed?.invoke()
    }
    MerchantSalesContent(state, viewModel::processIntent, modifier, onNavigateBack)
}

@Composable
fun MerchantSalesContent(
    state: MerchantSalesViewState,
    onIntent: (MerchantSalesViewIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null
) {
    var showScanner by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxSize()
            .background(SensusVioletBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(MerchantScreenPadding)
            .padding(bottom = MerchantMenuClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MerchantScreenHeader(title = stringResource(R.string.merchant_sales_title), onNavigateBack = onNavigateBack)
        SalesScanCard(enabled = !state.loading, onScanClick = { showScanner = true })
        SalesManualCodeCard(state, onIntent)
        MerchantSalesStatus(state, onNavigateBack)
    }
    if (showScanner && !state.loading) {
        QrScannerDialog(
            onQrDecoded = { code ->
                if (showScanner) {
                    showScanner = false
                    onIntent(MerchantSalesViewIntent.Scan(code))
                }
            },
            onDismiss = { showScanner = false },
            instructions = stringResource(R.string.claims_scan_instructions),
            securePolicy = SecureFlagPolicy.SecureOn
        )
    }
}

@Composable
private fun SalesScanCard(enabled: Boolean, onScanClick: () -> Unit) {
    Surface(color = BrandOrange, shape = MerchantCardShape, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = SCAN_ICON_ALPHA)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.merchant_sales_scan_title), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(stringResource(R.string.merchant_sales_scan_subtitle), fontSize = 12.sp, color = Color.White.copy(alpha = SCAN_SUBTITLE_ALPHA))
                }
            }
            Button(
                onClick = onScanClick,
                enabled = enabled,
                shape = SensusButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = BrandOrangeDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.claims_scan_qr), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SalesManualCodeCard(state: MerchantSalesViewState, onIntent: (MerchantSalesViewIntent) -> Unit) {
    MerchantCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.merchant_sales_manual_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SensusTextPrimary)
            OutlinedTextField(
                value = state.input,
                onValueChange = { onIntent(MerchantSalesViewIntent.Edit(it)) },
                label = { Text(stringResource(R.string.claims_code)) },
                leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                singleLine = true,
                enabled = !state.loading,
                shape = RoundedCornerShape(12.dp),
                colors = sensusOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            MerchantPrimaryButton(
                text = stringResource(R.string.claims_redeem),
                onClick = { onIntent(MerchantSalesViewIntent.Submit(state.input)) },
                enabled = state.input.isNotBlank() && state.result == null,
                loading = state.loading
            )
        }
    }
}

@Composable
private fun MerchantSalesStatus(state: MerchantSalesViewState, onNavigateBack: (() -> Unit)? = null) {
    if (state.loading) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SensusPurple) }
    }
    if (state.scanned && !state.loading && state.error == null) {
        Text(stringResource(R.string.claims_scan_ready), fontSize = 13.sp, color = SensusTextSecondary)
    }
    state.error?.let {
        Surface(color = SensusRedBg, shape = MerchantCardShape, modifier = Modifier.fillMaxWidth()) {
            Text(claimsErrorText(it), color = SensusRed, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
        }
    }
    state.result?.let { SalesRedeemedCard(redemption = it, onNavigateBack = onNavigateBack) }
}

@Composable
private fun SalesRedeemedCard(redemption: ClaimRedemption, onNavigateBack: (() -> Unit)? = null) {
    val redeemedAt = Instant.ofEpochMilli(redemption.redeemedAtEpochMs).toString()
    MerchantCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SensusSuccessBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = SensusSuccess, modifier = Modifier.size(28.dp))
            }
            Text(stringResource(R.string.merchant_sales_redeemed_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
            Text(
                stringResource(R.string.claims_redeemed, redeemedAt),
                fontSize = 12.sp,
                color = SensusSuccess,
                textAlign = TextAlign.Center
            )
            RedeemedProductsSummary(redemption)
            if (onNavigateBack != null) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onNavigateBack,
                    shape = SensusButtonShape,
                    colors = sensusOutlinedButtonColors(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.claims_back), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RedeemedProductsSummary(redemption: ClaimRedemption) {
    val items = redemption.items
    when {
        items.size <= 1 -> {
            val single = items.firstOrNull()
            val title = single?.offerTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.merchant_sales_single_item)
            RedeemedSingleProductRow(
                title = title,
                quantity = single?.quantity ?: redemption.totalUnits,
                unitPrice = single?.unitPrice,
                imageUrl = single?.imageUrl
            )
        }
        else -> RedeemedItemsListCard(totalUnits = redemption.totalUnits, items = items)
    }
}

@Composable
private fun RedeemedSingleProductRow(title: String, quantity: Int, unitPrice: Double?, imageUrl: String?) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SensusBackground,
        border = BorderStroke(1.dp, SensusCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RedeemedProductThumb(imageUrl = imageUrl, contentDescription = title, sizeDp = SINGLE_ITEM_THUMB_DP)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SensusTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${quantity}x unidad(es)",
                    fontSize = 12.sp,
                    color = SensusTextSecondary
                )
            }
            unitPrice?.let { price ->
                Text(
                    text = String.format(Locale.US, "$%.2f", price * quantity),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SensusVioletInk
                )
            }
        }
    }
}

@Composable
private fun RedeemedItemsListCard(totalUnits: Int, items: List<ClaimItemSummary>) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SensusBackground,
        border = BorderStroke(1.dp, SensusCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Productos canjeados ($totalUnits u.)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SensusTextPrimary
            )
            items.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = SensusCardBorder)
                val title = item.offerTitle?.takeIf { it.isNotBlank() } ?: item.offerId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RedeemedProductThumb(imageUrl = item.imageUrl, contentDescription = title, sizeDp = MULTI_ITEM_THUMB_DP)
                    Text(
                        text = "${item.quantity}x $title",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = SensusTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    item.unitPrice?.let { price ->
                        Text(
                            text = String.format(Locale.US, "$%.2f", price * item.quantity),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SensusVioletInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RedeemedProductThumb(imageUrl: String?, contentDescription: String, sizeDp: Int) {
    val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        if (raw.startsWith("http://", ignoreCase = true)) "https://${raw.drop("http://".length)}" else raw
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SensusVioletBg),
        contentAlignment = Alignment.Center
    ) {
        if (cleanUrl != null) {
            AsyncImage(
                model = cleanUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = SensusVioletInk, modifier = Modifier.size((sizeDp / 2).dp))
        }
    }
}
