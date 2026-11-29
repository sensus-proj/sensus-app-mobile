package com.example.sensus.presentation.buyer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sensus.R
import com.example.sensus.domain.model.OfferClaim
import com.example.sensus.domain.model.ProductOffer
import com.example.sensus.theme.BrandOrange
import com.example.sensus.theme.BrandOrangeDark
import com.example.sensus.theme.SensusButtonShape
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusSuccess
import com.example.sensus.theme.SensusSuccessBg
import com.example.sensus.theme.SensusTextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CELEBRATION_BURST_MS = 1400
private const val CELEBRATION_PULSE_MS = 1100
private const val CONFETTI_COUNT = 12
private const val CONFETTI_BASE_RADIUS_FACTOR = 0.24f
private const val CONFETTI_SPREAD_FACTOR = 0.22f
private const val CONFETTI_DOT_BASE_DP = 4f
private const val CONFETTI_DOT_STEP_DP = 2f
private const val CELEBRATION_PULSE_MIN = 0.96f
private const val CELEBRATION_PULSE_MAX = 1.08f
private const val CELEBRATION_HALO_ALPHA = 0.22f
private const val CELEBRATION_DOT_MAX_ALPHA = 0.85f
private const val CELEBRATION_DOT_MIN_ALPHA = 0.2f
private const val DEGREES_FULL_CIRCLE = 2.0
private const val ODD_CONFETTI_DIVISOR = 2
private val RedeemedCardShape = RoundedCornerShape(16.dp)

/**
 * Vista animada para el comprador en cuanto el comercio canjea el código QR.
 */
@Composable
internal fun ClaimRedeemedCelebrationSection(offer: ProductOffer, claim: OfferClaim, onNavigateBack: () -> Unit) {
    ClaimRedeemedHeroCard(storeName = offer.storeName)
    val multiUnit = claim.totalUnits > 1 || claim.items.size > 1
    if (multiUnit) {
        ClaimItemsCard(
            title = stringResource(R.string.claims_reserved_units, claim.totalUnits),
            lines = claim.items.map { stringResource(R.string.claims_item_line, it.quantity, it.offerTitle ?: it.offerId) }
        )
    } else {
        ClaimProductCard(offer)
    }
    ClaimRedeemedBackButton(onClick = onNavigateBack)
}

@Composable
private fun ClaimRedeemedHeroCard(storeName: String) {
    Surface(
        color = SensusSuccessBg,
        shape = RedeemedCardShape,
        border = BorderStroke(1.dp, SensusSuccess),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ClaimRedeemedBurstBadge()
            Text(
                text = stringResource(R.string.claims_buyer_redeemed_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = SensusSuccess,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.claims_buyer_redeemed_thanks, storeName),
                fontSize = 14.sp,
                color = SensusTextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ClaimRedeemedBurstBadge() {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val popScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "redeemed_pop"
    )
    val pulseTransition = rememberInfiniteTransition(label = "redeemed_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = CELEBRATION_PULSE_MIN,
        targetValue = CELEBRATION_PULSE_MAX,
        animationSpec = infiniteRepeatable(tween(CELEBRATION_PULSE_MS), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    val burstProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CELEBRATION_BURST_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "burst_progress"
    )
    Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
        ConfettiBurstCanvas(progress = burstProgress)
        Box(
            modifier = Modifier
                .size(84.dp)
                .scale(popScale * pulseScale)
                .clip(CircleShape)
                .background(SensusSuccess.copy(alpha = CELEBRATION_HALO_ALPHA)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SensusSuccess),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun ConfettiBurstCanvas(progress: Float) {
    val palette = listOf(SensusSuccess, BrandOrange, SensusPurple, BrandOrangeDark)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * (CONFETTI_BASE_RADIUS_FACTOR + CONFETTI_SPREAD_FACTOR * progress)
        val dotAlpha = (1f - progress).coerceIn(CELEBRATION_DOT_MIN_ALPHA, CELEBRATION_DOT_MAX_ALPHA)
        for (index in 0 until CONFETTI_COUNT) {
            val angle = DEGREES_FULL_CIRCLE * PI * index / CONFETTI_COUNT
            val x = center.x + (cos(angle) * radius).toFloat()
            val y = center.y + (sin(angle) * radius).toFloat()
            val dotRadius = (CONFETTI_DOT_BASE_DP + (index % ODD_CONFETTI_DIVISOR) * CONFETTI_DOT_STEP_DP).dp.toPx()
            drawCircle(
                color = palette[index % palette.size].copy(alpha = dotAlpha),
                radius = dotRadius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun ClaimRedeemedBackButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = SensusButtonShape,
        colors = ButtonDefaults.buttonColors(containerColor = SensusSuccess, contentColor = Color.White),
        contentPadding = PaddingValues(vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.claims_back), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
