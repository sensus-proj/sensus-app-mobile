package com.example.sensus.presentation.buyer

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensus.R
import com.example.sensus.domain.model.OfferDetails
import com.example.sensus.domain.model.ProductOffer
import com.example.sensus.domain.model.publishedHours
import com.example.sensus.presentation.common.ComposeUiModel
import com.example.sensus.presentation.common.NavigationIntentUtils
import com.example.sensus.theme.SensusBackground
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusRed
import com.example.sensus.theme.SensusTextPrimary
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.sensusTextButtonColors

@Composable
fun ProductDetailScreen(
    cartViewModel: CartViewModel = hiltViewModel(),
    offer: ProductOffer,
    callbacks: ProductDetailCallbacks,
    modifier: Modifier = Modifier,
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val favoritesViewModel: FavoritesViewModel = hiltViewModel()
    val savedInterestsViewModel: SavedInterestsViewModel = hiltViewModel()
    val friendsViewModel: FriendsViewModel = hiltViewModel()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val favoritesState by favoritesViewModel.viewState.collectAsStateWithLifecycle()
    val savedState by savedInterestsViewModel.viewState.collectAsStateWithLifecycle()
    val friendsState by friendsViewModel.viewState.collectAsStateWithLifecycle()
    var showShareSheet by remember(offer.id) { mutableStateOf(false) }
    var showAddedNotice by remember(offer.id) { mutableStateOf(false) }
    var pendingStoreConflict by remember(offer.id) { mutableStateOf<CartViewEffect.StoreConflict?>(null) }

    ProductDetailEffects(offer, callbacks.refreshSignal, viewModel, callbacks.onRequireAuth)
    FavoritesEffectHandler(favoritesViewModel = favoritesViewModel, onRequireAuth = callbacks.onRequireAuth)
    SavedInterestsEffectHandler(savedViewModel = savedInterestsViewModel, onRequireAuth = callbacks.onRequireAuth)
    ShareOfferEffectsHandler(friendsViewModel, onShared = { showShareSheet = false }, onRequireAuth = callbacks.onRequireAuth)
    ProductDetailCartEffects(
        cartViewModel = cartViewModel,
        onAdded = { showAddedNotice = true },
        onStoreConflict = { pendingStoreConflict = it }
    )

    ProductDetailContent(
        offer = offer,
        state = state,
        actions = ProductDetailActions(
            navigation = callbacks,
            onIntent = viewModel::dispatchIntent,
            onAddToCart = { current, quantity -> cartViewModel.dispatchIntent(CartViewIntent.AddOffer(current, quantity)) },
            isSaved = offer.id in favoritesState.favoriteOfferIds,
            onToggleSaved = { target -> favoritesViewModel.dispatchIntent(FavoritesViewIntent.ToggleFavorite(target)) },
            isPinned = offer.id in savedState.savedOfferIds,
            onTogglePinned = { target -> savedInterestsViewModel.dispatchIntent(SavedInterestsViewIntent.ToggleOffer(target)) },
            onShareOffer = { if (friendsState.isGuest) callbacks.onRequireAuth() else showShareSheet = true },
            showAddedNotice = showAddedNotice
        ),
        modifier = modifier
    )

    ProductDetailDialogsHost(
        dialogState = ProductDetailDialogState(
            showShare = showShareSheet,
            shareOffer = state.details?.offer ?: offer,
            friendsState = friendsState,
            conflictEffect = pendingStoreConflict
        ),
        friendsViewModel = friendsViewModel,
        onDismissShare = { showShareSheet = false },
        onDismissConflict = { pendingStoreConflict = null },
        onConfirmConflict = { conflict ->
            pendingStoreConflict = null
            cartViewModel.dispatchIntent(CartViewIntent.ReplaceWithOffer(conflict.offer, conflict.quantity))
        }
    )
}

private data class ProductDetailDialogState(
    val showShare: Boolean,
    val shareOffer: ProductOffer,
    val friendsState: FriendsViewState,
    val conflictEffect: CartViewEffect.StoreConflict?
)

@Composable
private fun ProductDetailCartEffects(cartViewModel: CartViewModel, onAdded: () -> Unit, onStoreConflict: (CartViewEffect.StoreConflict) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(cartViewModel) {
        cartViewModel.viewEffect.collect { effect ->
            when (effect) {
                is CartViewEffect.Added -> {
                    onAdded()
                    Toast.makeText(context, context.getString(R.string.detail_added_to_cart), Toast.LENGTH_SHORT).show()
                }
                is CartViewEffect.StoreConflict -> onStoreConflict(effect)
                is CartViewEffect.OpenClaim -> Unit
            }
        }
    }
}

@Composable
private fun ProductDetailDialogsHost(
    dialogState: ProductDetailDialogState,
    friendsViewModel: FriendsViewModel,
    onDismissShare: () -> Unit,
    onDismissConflict: () -> Unit,
    onConfirmConflict: (CartViewEffect.StoreConflict) -> Unit
) {
    if (dialogState.showShare) {
        ShareOfferToFriendsDialog(
            offer = dialogState.shareOffer,
            friends = dialogState.friendsState.friends,
            isSharing = dialogState.friendsState.isSharingOffer,
            actions = ShareOfferDialogActions(
                onRefreshFriends = { friendsViewModel.dispatchIntent(FriendsViewIntent.Refresh) },
                onDismiss = onDismissShare,
                onSendToFriends = { recipientIds ->
                    onDismissShare()
                    friendsViewModel.dispatchIntent(FriendsViewIntent.ShareOffer(dialogState.shareOffer.id, recipientIds))
                }
            )
        )
    }
    dialogState.conflictEffect?.let { conflict ->
        StoreConflictAlertDialog(
            conflict = conflict.conflict,
            onConfirmReplace = { onConfirmConflict(conflict) },
            onDismiss = onDismissConflict
        )
    }
}

@Composable
private fun ProductDetailEffects(offer: ProductOffer, refreshSignal: Int, viewModel: ProductDetailViewModel, onRequireAuth: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(offer.id, refreshSignal) {
        viewModel.dispatchIntent(ProductDetailViewIntent.Load(offer.id, offer.likesCount, offer.isLikedByMe))
    }
    LaunchedEffect(viewModel) {
        viewModel.viewEffect.collect { effect ->
            when (effect) {
                ProductDetailViewEffect.RequireAuth -> onRequireAuth()
                is ProductDetailViewEffect.ShowMessage -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun ShareOfferEffectsHandler(friendsViewModel: FriendsViewModel, onShared: () -> Unit, onRequireAuth: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(friendsViewModel) {
        friendsViewModel.viewEffect.collect { effect ->
            when (effect) {
                is FriendsViewEffect.OfferShared -> onShared()
                is FriendsViewEffect.ShowMessage -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                FriendsViewEffect.RequireAuth -> onRequireAuth()
                FriendsViewEffect.OpenFriendsTab -> Unit
            }
        }
    }
}

@Composable
internal fun ProductDetailContent(offer: ProductOffer, state: ProductDetailViewState, actions: ProductDetailActions, modifier: Modifier = Modifier) {
    val detailOffer = state.details?.offer
    val current = detailOffer?.copy(
        distanceMeters = offer.distanceMeters,
        merchantProfile = detailOffer.merchantProfile ?: offer.merchantProfile?.takeIf { it.id == detailOffer.merchantId }
    ) ?: offer.copy(isVerified = false, rating = 0.0, reviewCount = 0)
    val canClaim = state.details?.canClaim(System.currentTimeMillis()) == true
    Column(modifier = modifier.fillMaxSize().background(SensusBackground)) {
        ProductDetailScrollSection(
            offer = current,
            showAddedNotice = actions.showAddedNotice,
            state = state,
            actions = actions,
            modifier = Modifier.weight(1f)
        )
        ProductDetailBottomBar(
            offer = current,
            quantity = state.quantity,
            actions = ProductBottomBarActions(
                enabled = canClaim,
                onAddToCart = {
                    if (state.details?.canClaim(System.currentTimeMillis()) == true) {
                        actions.onAddToCart(current, state.quantity)
                    }
                },
                onApartarDirect = {
                    if (state.details?.hasActiveClaim == true) {
                        actions.navigation.onViewActiveClaim(current)
                    } else if (state.details?.canClaim(System.currentTimeMillis()) == true) {
                        actions.navigation.onApartarDirect(current, state.quantity)
                    }
                },
                hasActiveClaim = state.details?.hasActiveClaim == true,
                allowAddToCart = actions.navigation.allowAddToCart,
                quantity = state.quantity
            )
        )
        if (state.showReportDialog) {
            ReportContentDialog(
                model = ReportDialogModel(
                    targetLabel = current.name,
                    isSubmitting = state.isSubmittingReport,
                    errorMessage = state.reportError
                ),
                onDismiss = { actions.onIntent(ProductDetailViewIntent.CloseReport) },
                onSubmit = { reason, details ->
                    actions.onIntent(ProductDetailViewIntent.SubmitReport(current.id, reason, details))
                }
            )
        }
    }
}

@Composable
private fun ProductDetailScrollSection(
    offer: ProductOffer,
    showAddedNotice: Boolean,
    state: ProductDetailViewState,
    actions: ProductDetailActions,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val quantity = state.quantity
    val callbacks = actions.navigation
    val hasCoordinates = offer.latitude.isFinite() && offer.longitude.isFinite()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        ProductDetailTopBar(
            actions = ProductDetailTopBarActions(
                onNavigateBack = callbacks.onNavigateBack,
                onShareClick = actions.onShareOffer,
                onFavoriteClick = { actions.onToggleSaved(offer) },
                onPinClick = { actions.onTogglePinned(offer) },
                isFavorite = actions.isSaved,
                isPinned = actions.isPinned
            )
        )
        ProductDetailStatus(state) { actions.onIntent(ProductDetailViewIntent.Load(offer.id)) }
        if (showAddedNotice) {
            ProductAddedNoticeBanner(storeName = offer.storeName)
        }
        ProductVisualHeroCard(offer = offer)
        Spacer(modifier = Modifier.height(16.dp))
        ProductTitleAndDatesSection(offer = offer)
        Spacer(modifier = Modifier.height(12.dp))
        ProductDetailSocialSection(offer = offer, state = state, actions = actions)
        QuantitySelectorCard(
            quantity = quantity,
            maxUnits = offer.unitsLeft,
            reservedUnits = offer.reservedUnits,
            onDecrease = { if (quantity > 1) actions.onIntent(ProductDetailViewIntent.ChangeQuantity(quantity - 1)) },
            onIncrease = { if (quantity < offer.unitsLeft) actions.onIntent(ProductDetailViewIntent.ChangeQuantity(quantity + 1)) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        ProductMerchantCard(
            offer = offer,
            hasRouteNavigation = callbacks.onNavigateToRoute != null && hasCoordinates,
            onGoogleMapsClick = {
                if (hasCoordinates) NavigationIntentUtils.launchGoogleMapsDirections(context, offer.latitude, offer.longitude, offer.storeName)
            },
            onRouteClick = { callbacks.onNavigateToRoute?.invoke(offer) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        MerchantScheduleAndPayments(offer)
        ProductDescriptionCard(description = offer.description, quantity = quantity)
        if (state.alternatives.isNotEmpty()) {
            ProductDetailAlternativesSection(
                alternatives = state.alternatives,
                onSelectAlternative = { altOffer ->
                    actions.onIntent(ProductDetailViewIntent.Load(altOffer.id))
                }
            )
        }
    }
}

@Composable
private fun ProductDetailSocialSection(offer: ProductOffer, state: ProductDetailViewState, actions: ProductDetailActions) {
    ProductSocialLikeRow(
        likesCount = state.likesCount,
        isLiked = state.isLiked,
        isBusy = state.isTogglingLike,
        onToggleLike = { actions.onIntent(ProductDetailViewIntent.ToggleLike(offer.id)) }
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
        onClick = { actions.onIntent(ProductDetailViewIntent.OpenReport) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Flag,
            contentDescription = null,
            tint = SensusPurple,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.ft19_report_product),
            color = SensusTextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun ProductDetailAlternativesSection(
    alternatives: List<com.example.sensus.domain.model.OfferAlternativeItem>,
    onSelectAlternative: (ProductOffer) -> Unit
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Ofertas similares cerca de ti",
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = SensusTextPrimary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
    alternatives.forEach { alt ->
        val altOffer = alt.toProductOffer()
        ProductOfferCard(
            offer = altOffer,
            onClick = { onSelectAlternative(altOffer) }
        )
    }
}

@Composable
private fun MerchantScheduleAndPayments(offer: ProductOffer) {
    MerchantOpenStatusText(offer.merchantProfile)
    offer.merchantProfile?.horarios.orEmpty().forEach { day ->
        val hours = if (day.estaCerrado) stringResource(R.string.discovery_day_closed) else day.publishedHours()
        if (hours != null) Text(stringResource(R.string.discovery_day_schedule, day.dia, hours))
    }
    val methods = offer.merchantProfile?.paymentMethods.orEmpty()
    if (methods.isNotEmpty()) Text(stringResource(R.string.discovery_payment_methods, methods.joinToString(", ")))
}

@Composable
internal fun ProductDetailStatus(state: ProductDetailViewState, onRetry: () -> Unit) {
    when {
        state.isLoading -> Text(stringResource(R.string.detail_refreshing), modifier = Modifier.padding(16.dp))
        state.error != null -> Column(modifier = Modifier.padding(16.dp)) {
            Text(state.error.message, color = SensusRed)
            TextButton(colors = sensusTextButtonColors(), onClick = onRetry) { Text(stringResource(R.string.detail_retry)) }
        }
        else -> state.details?.let { ProductAvailabilityNotice(it, System.currentTimeMillis()) }
    }
}

@Composable
private fun ProductAvailabilityNotice(details: OfferDetails, nowMillis: Long) {
    val message = when {
        details.hasActiveClaim -> stringResource(R.string.detail_active_claim)
        details.isSoldOut -> stringResource(R.string.detail_sold_out)
        details.isExpired(nowMillis) -> stringResource(R.string.detail_expired)
        !details.canClaim(nowMillis) -> stringResource(R.string.detail_unavailable)
        details.hasLowStock -> pluralStringResource(R.plurals.detail_low_stock, details.offer.unitsLeft, details.offer.unitsLeft)
        else -> return
    }
    Text(message, modifier = Modifier.padding(16.dp))
}

@ComposeUiModel
internal data class ProductDetailActions(
    val navigation: ProductDetailCallbacks,
    val onIntent: (ProductDetailViewIntent) -> Unit,
    val onAddToCart: (ProductOffer, Int) -> Unit,
    val isSaved: Boolean = false,
    val onToggleSaved: (ProductOffer) -> Unit = {},
    val isPinned: Boolean = false,
    val onTogglePinned: (ProductOffer) -> Unit = {},
    val onShareOffer: () -> Unit = {},
    val showAddedNotice: Boolean = false
)
