package com.example.sensus.presentation.buyer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sensus.R
import com.example.sensus.domain.model.AddToCartResult
import com.example.sensus.domain.model.ProductOffer
import com.example.sensus.presentation.common.ComposeUiModel
import com.example.sensus.theme.Ink
import com.example.sensus.theme.SensusBackground
import com.example.sensus.theme.SensusButtonShape
import com.example.sensus.theme.SensusDisabled
import com.example.sensus.theme.SensusDiscountTag
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusRating
import com.example.sensus.theme.SensusRed
import com.example.sensus.theme.SensusSuccess
import com.example.sensus.theme.SensusSurface
import com.example.sensus.theme.SensusTextMuted
import com.example.sensus.theme.SensusTextPrimary
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.SensusVioletBg
import com.example.sensus.theme.SensusVioletInk
import com.example.sensus.theme.sensusOutlinedButtonColors
import com.example.sensus.theme.sensusTextButtonColors
import java.util.Locale

private const val NOTICE_BG_ALPHA = 0.15f
private const val STEPPER_ACTIVE_ALPHA = 0.12f
private const val STORE_AVATAR_ALPHA = 0.1f
private const val IMPACT_BG_ALPHA = 0.1f

@ComposeUiModel
data class ProductDetailCallbacks(
    val onNavigateBack: () -> Unit = {},
    val onApartarClick: (ProductOffer) -> Unit = {},
    val onApartarDirect: (ProductOffer, Int) -> Unit = { off, _ -> onApartarClick(off) },
    val onNavigateToRoute: ((ProductOffer) -> Unit)? = null,
    val onViewActiveClaim: (ProductOffer) -> Unit = onApartarClick,
    val onRequireAuth: () -> Unit = {},
    val allowAddToCart: Boolean = true,
    val refreshSignal: Int = 0
)

@ComposeUiModel
internal data class ProductDetailTopBarActions(
    val onNavigateBack: () -> Unit,
    val onShareClick: () -> Unit,
    val onFavoriteClick: () -> Unit,
    val onPinClick: () -> Unit = {},
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false
)

@Composable
internal fun ProductDetailTopBar(actions: ProductDetailTopBarActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleWhiteIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Regresar", actions.onNavigateBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleWhiteIconButton(Icons.Default.Share, "Compartir", actions.onShareClick)
            CirclePinIconButton(isPinned = actions.isPinned, onClick = actions.onPinClick)
            CircleFavoriteIconButton(isFavorite = actions.isFavorite, onClick = actions.onFavoriteClick)
        }
    }
}

@Composable
private fun CirclePinIconButton(isPinned: Boolean, onClick: () -> Unit) {
    val containerColor = if (isPinned) SensusPurple else SensusSurface
    val iconTint = if (isPinned) Color.White else SensusVioletInk
    val iconVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin
    val desc = if (isPinned) {
        stringResource(R.string.saved_interests_pin_saved)
    } else {
        stringResource(R.string.saved_interests_pin_add)
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
    ) {
        Icon(imageVector = iconVector, contentDescription = desc, tint = iconTint)
    }
}

@Composable
private fun CircleFavoriteIconButton(isFavorite: Boolean, onClick: () -> Unit) {
    val containerColor = if (isFavorite) SensusPurple else SensusSurface
    val iconTint = if (isFavorite) Color.White else SensusVioletInk
    val iconVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    val desc = if (isFavorite) {
        stringResource(R.string.favorites_remove_cd)
    } else {
        stringResource(R.string.favorites_add_cd)
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
    ) {
        Icon(imageVector = iconVector, contentDescription = desc, tint = iconTint)
    }
}

@Composable
internal fun ProductSocialLikeRow(likesCount: Int, isLiked: Boolean, isBusy: Boolean, onToggleLike: () -> Unit) {
    val containerColor = if (isLiked) SensusRed.copy(alpha = NOTICE_BG_ALPHA) else Color.White
    val contentColor = if (isLiked) SensusRed else SensusTextSecondary
    val label = if (isLiked) "Te gusta" else "Me gusta"
    val countLabel = if (likesCount == 1) "1 persona dio me gusta" else "$likesCount personas dieron me gusta"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, if (isLiked) SensusRed else SensusVioletBg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isBusy, onClick = onToggleLike)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = contentColor)
            }
            Text(
                text = countLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isLiked) SensusRed else SensusTextMuted
            )
        }
    }
}

@Composable
private fun CircleWhiteIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(SensusSurface)
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = SensusVioletInk)
    }
}

@Composable
internal fun ProductAddedNoticeBanner(storeName: String) {
    Surface(
        color = SensusSuccess.copy(alpha = NOTICE_BG_ALPHA),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SensusSuccess, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Agregado a la bolsa de $storeName",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SensusSuccess
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductVisualHeroCard(offer: ProductOffer) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SensusSurface),
        contentAlignment = Alignment.Center
    ) {
        if (!offer.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = offer.imageUrl,
                contentDescription = offer.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(imageVector = Icons.Default.CleaningServices, contentDescription = offer.name, tint = SensusVioletInk, modifier = Modifier.size(80.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = offer.category, fontSize = 13.sp, color = SensusTextMuted)
            }
        }
        HeroAvailabilityBadges(
            offer = offer,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroAvailabilityBadges(offer: ProductOffer, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(color = SensusDiscountTag, shape = RoundedCornerShape(8.dp)) {
            Text(
                text = "-${offer.discountPercent}%",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(color = SensusPurple, shape = RoundedCornerShape(8.dp)) {
            Text(
                text = "Disponibles: ${offer.unitsLeft}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(color = SensusVioletBg, shape = RoundedCornerShape(8.dp)) {
            Text(
                text = "Apartadas: ${offer.reservedUnits}",
                color = SensusVioletInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductTitleAndDatesSection(offer: ProductOffer) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(text = offer.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Caducidad", tint = SensusVioletInk, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Caduca: ${offer.expirationDate}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SensusVioletInk)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.AccessTime, contentDescription = "Tiempo", tint = SensusTextSecondary, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Límite: ${offer.timeToCollectMinutes} min", fontSize = 13.sp, color = SensusTextSecondary)
            }
        }
    }
}

@Composable
internal fun QuantitySelectorCard(quantity: Int, maxUnits: Int, onDecrease: () -> Unit, onIncrease: () -> Unit, reservedUnits: Int = 0) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SensusSurface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Selecciona cantidad a apartar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
                Text(
                    text = "$quantity de $maxUnits disponibles · $reservedUnits apartadas",
                    fontSize = 13.sp,
                    color = SensusTextMuted
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuantityCircleButton(Icons.Default.Remove, "Disminuir", quantity > 1, onDecrease)
                Text(text = "$quantity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SensusVioletInk)
                QuantityCircleButton(Icons.Default.Add, "Aumentar", quantity < maxUnits, onIncrease)
            }
        }
    }
}

@Composable
private fun QuantityCircleButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (enabled) SensusPurple.copy(alpha = STEPPER_ACTIVE_ALPHA) else SensusVioletBg,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (enabled) SensusPurple else SensusDisabled,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun ProductMerchantCard(offer: ProductOffer, hasRouteNavigation: Boolean, onGoogleMapsClick: () -> Unit, onRouteClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SensusSurface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            MerchantCardHeaderRow(offer = offer)
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SensusBackground)
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.LocationOn, contentDescription = "Dirección", tint = SensusVioletInk, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${offer.address} • A ${offer.formattedDistance}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SensusTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            MerchantNavigationButtons(hasRouteNavigation, onGoogleMapsClick, onRouteClick)
        }
    }
}

@Composable
private fun MerchantCardHeaderRow(offer: ProductOffer) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SensusPurple.copy(alpha = STORE_AVATAR_ALPHA)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.Storefront, contentDescription = "Comercio", tint = SensusVioletInk, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = offer.storeName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
                if (offer.isVerified) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Verificado", tint = SensusSuccess, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Comercio verificado", fontSize = 11.sp, color = SensusSuccess, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (offer.reviewCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Star, contentDescription = "Rating", tint = SensusRating, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "${offer.rating}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
                Text(text = " (${offer.reviewCount})", fontSize = 11.sp, color = SensusTextMuted)
            }
        }
    }
}

@Composable
private fun MerchantNavigationButtons(hasRouteNavigation: Boolean, onGoogleMapsClick: () -> Unit, onRouteClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onGoogleMapsClick,
            shape = SensusButtonShape,
            colors = ButtonDefaults.buttonColors(containerColor = SensusPurple),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            Icon(imageVector = Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Cómo llegar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        if (hasRouteNavigation) {
            OutlinedButton(
                colors = sensusOutlinedButtonColors(),
                onClick = onRouteClick,
                shape = SensusButtonShape,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(imageVector = Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp), tint = SensusVioletInk)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Ruta Sensus", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SensusVioletInk)
            }
        }
    }
}

@Composable
internal fun ProductDescriptionCard(description: String, quantity: Int) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SensusSurface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Descripción de la oferta", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = description, fontSize = 13.sp, color = SensusTextSecondary, lineHeight = 18.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SensusSuccess.copy(alpha = IMPACT_BG_ALPHA))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Impacto", tint = SensusSuccess, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Evitas el desperdicio de $quantity lote(s) en perfecto estado.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SensusSuccess
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductDetailBottomBar(offer: ProductOffer, quantity: Int, actions: ProductBottomBarActions, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shadowElevation = 2.dp,
        color = SensusSurface
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProductBottomPriceSummary(offer = offer, quantity = quantity)
            ProductBottomActionButtons(actions)
        }
    }
}

@Composable
private fun ProductBottomPriceSummary(offer: ProductOffer, quantity: Int) {
    val totalDiscount = offer.discountPrice * quantity
    val totalOriginal = offer.originalPrice * quantity
    Column {
        Text(text = "Total ($quantity u.):", fontSize = 11.sp, color = SensusTextMuted)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$${String.format(Locale.US, "%.2f", totalDiscount)}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = SensusVioletInk
            )
            Text(
                text = " MXN",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SensusVioletInk,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$${String.format(Locale.US, "%.2f", totalOriginal)}",
                fontSize = 13.sp,
                color = SensusTextMuted,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun ProductBottomActionButtons(actions: ProductBottomBarActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (actions.allowAddToCart) {
            OutlinedButton(
                colors = sensusOutlinedButtonColors(),
                onClick = actions.onAddToCart,
                enabled = actions.enabled,
                shape = SensusButtonShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddShoppingCart,
                    contentDescription = "Agregar a la bolsa",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Button(
            onClick = actions.onApartarDirect,
            enabled = actions.enabled || actions.hasActiveClaim,
            shape = SensusButtonShape,
            colors = ButtonDefaults.buttonColors(containerColor = SensusPurple),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(imageVector = Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            val labelText = when {
                actions.hasActiveClaim -> stringResource(R.string.detail_view_active_claim)
                actions.quantity > 1 -> stringResource(R.string.detail_claim_units, actions.quantity)
                else -> stringResource(R.string.detail_claim_one)
            }
            Text(
                text = labelText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun StoreConflictAlertDialog(conflict: AddToCartResult.StoreConflict, onConfirmReplace: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Bolsa de otra tienda", fontWeight = FontWeight.Bold, color = SensusTextPrimary) },
        text = {
            Text(
                text = "Tu bolsa ya contiene productos de '${conflict.currentStoreName}'. " +
                    "Solo puedes apartar ofertas del mismo comercio a la vez.\n\n" +
                    "¿Deseas vaciar tu bolsa actual para agregar las ofertas de '${conflict.newStoreName}'?",
                fontSize = 13.sp,
                color = SensusTextSecondary
            )
        },
        confirmButton = {
            Button(shape = SensusButtonShape, onClick = onConfirmReplace, colors = ButtonDefaults.buttonColors(containerColor = SensusPurple)) {
                Text("Vaciar y agregar")
            }
        },
        dismissButton = {
            TextButton(colors = sensusTextButtonColors(), onClick = onDismiss) {
                Text("Conservar bolsa", color = SensusTextSecondary)
            }
        }
    )
}

@ComposeUiModel
internal data class ProductBottomBarActions(
    val enabled: Boolean,
    val onAddToCart: () -> Unit,
    val onApartarDirect: () -> Unit,
    val hasActiveClaim: Boolean = false,
    val allowAddToCart: Boolean = true,
    val quantity: Int = 1
)
