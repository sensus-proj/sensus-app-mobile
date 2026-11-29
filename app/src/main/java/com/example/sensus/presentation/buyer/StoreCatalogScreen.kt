package com.example.sensus.presentation.buyer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensus.domain.model.MapStoreCluster
import com.example.sensus.domain.model.ProductOffer
import com.example.sensus.presentation.common.ComposeUiModel
import com.example.sensus.theme.SensusBackground
import com.example.sensus.theme.SensusButtonShape
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusTextMuted
import com.example.sensus.theme.SensusTextPrimary
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.sensusTextButtonColors

private const val CATALOG_GRID_COLUMNS = 2
private const val CATALOG_CART_CLEARANCE_DP = 84
private const val CATALOG_DEFAULT_BOTTOM_DP = 24

@ComposeUiModel
data class StoreCatalogCallbacks(
    val onNavigateBack: () -> Unit = {},
    val onProductClick: (ProductOffer) -> Unit = {},
    val onRequireAuth: () -> Unit = {},
    val onStoreHeaderClick: (MapStoreCluster) -> Unit = {},
    val onOpenCart: () -> Unit = {},
    val isTopOverlay: Boolean = true
)

@Composable
fun StoreCatalogScreen(
    cluster: MapStoreCluster,
    callbacks: StoreCatalogCallbacks,
    modifier: Modifier = Modifier,
    cartViewModel: CartViewModel = hiltViewModel()
) {
    val savedViewModel: SavedInterestsViewModel = hiltViewModel()
    val savedState by savedViewModel.viewState.collectAsStateWithLifecycle()
    val cartState by cartViewModel.viewState.collectAsStateWithLifecycle()
    SavedInterestsEffectHandler(savedViewModel = savedViewModel, onRequireAuth = callbacks.onRequireAuth)

    val cart = cartState.storeCart
    val hasStoreBag = !cart.isEmpty
    var showLeaveBagDialog by remember(cluster.storeKey) { mutableStateOf(false) }
    val attemptNavigateBack: () -> Unit = {
        if (hasStoreBag) showLeaveBagDialog = true else callbacks.onNavigateBack()
    }

    BackHandler(enabled = callbacks.isTopOverlay && hasStoreBag) {
        showLeaveBagDialog = true
    }

    val availableCategories = remember(cluster.allStoreOffers) {
        cluster.allStoreOffers.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
    }
    var selectedCategory by remember(cluster.storeKey) { mutableStateOf<String?>(null) }
    val visibleOffers = remember(cluster.allStoreOffers, selectedCategory) {
        val filter = selectedCategory
        if (filter == null) cluster.allStoreOffers else cluster.allStoreOffers.filter { it.category.equals(filter, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        containerColor = SensusBackground,
        topBar = { StoreCatalogTopBar(storeName = cluster.storeName, offersCount = visibleOffers.size, onNavigateBack = attemptNavigateBack) }
    ) { innerPadding ->
        StoreCatalogBodyContent(
            bodyState = StoreCatalogBodyState(
                cluster = cluster,
                categories = availableCategories,
                selectedCategory = selectedCategory,
                visibleOffers = visibleOffers,
                savedOfferIds = savedState.savedOfferIds,
                cartItemCount = cart.totalItemsCount
            ),
            onSelectCategory = { selectedCategory = it },
            onToggleSave = { savedViewModel.dispatchIntent(SavedInterestsViewIntent.ToggleOffer(it)) },
            callbacks = callbacks,
            modifier = Modifier.padding(innerPadding)
        )
    }

    if (showLeaveBagDialog) {
        LeaveStoreCartDialog(
            storeName = cluster.storeName,
            itemCount = cart.totalItemsCount,
            onConfirmLeave = {
                showLeaveBagDialog = false
                cartViewModel.dispatchIntent(CartViewIntent.ClearCart)
                callbacks.onNavigateBack()
            },
            onDismiss = { showLeaveBagDialog = false }
        )
    }
}

private data class StoreCatalogBodyState(
    val cluster: MapStoreCluster,
    val categories: List<String>,
    val selectedCategory: String?,
    val visibleOffers: List<ProductOffer>,
    val savedOfferIds: Set<String>,
    val cartItemCount: Int
)

@Composable
private fun StoreCatalogBodyContent(
    bodyState: StoreCatalogBodyState,
    onSelectCategory: (String?) -> Unit,
    onToggleSave: (ProductOffer) -> Unit,
    callbacks: StoreCatalogCallbacks,
    modifier: Modifier = Modifier
) {
    val hasStoreBag = bodyState.cartItemCount > 0
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            StoreCatalogHeaderCard(
                cluster = bodyState.cluster,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                onHeaderClick = { callbacks.onStoreHeaderClick(bodyState.cluster) }
            )
            if (bodyState.categories.isNotEmpty()) {
                StoreCatalogCategoryRow(
                    categories = bodyState.categories,
                    selectedCategory = bodyState.selectedCategory,
                    onSelectCategory = onSelectCategory
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            StoreCatalogGridBody(
                offers = bodyState.visibleOffers,
                savedOfferIds = bodyState.savedOfferIds,
                bottomPaddingDp = if (hasStoreBag) CATALOG_CART_CLEARANCE_DP else CATALOG_DEFAULT_BOTTOM_DP,
                onProductClick = callbacks.onProductClick,
                onSaveClick = onToggleSave
            )
        }
        if (hasStoreBag) {
            FloatingMapCartPill(
                itemCount = bodyState.cartItemCount,
                onClick = callbacks.onOpenCart,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun LeaveStoreCartDialog(storeName: String, itemCount: Int, onConfirmLeave: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Vas a dejar pasar estas ofertas?", fontWeight = FontWeight.Bold, color = SensusTextPrimary) },
        text = {
            Text(
                text = "Tienes $itemCount producto(s) en tu bolsa de $storeName. " +
                    "La bolsa solo aplica dentro de esta tienda; si sales, se vaciará.\n\n" +
                    "¿Deseas quitar tus productos y salir?",
                fontSize = 13.sp,
                color = SensusTextSecondary
            )
        },
        confirmButton = {
            Button(
                shape = SensusButtonShape,
                onClick = onConfirmLeave,
                colors = ButtonDefaults.buttonColors(containerColor = SensusPurple)
            ) {
                Text("Quitar y salir")
            }
        },
        dismissButton = {
            TextButton(colors = sensusTextButtonColors(), onClick = onDismiss) {
                Text("Seguir viendo", color = SensusTextSecondary)
            }
        }
    )
}

@Composable
private fun StoreCatalogGridBody(
    offers: List<ProductOffer>,
    savedOfferIds: Set<String>,
    bottomPaddingDp: Int,
    onProductClick: (ProductOffer) -> Unit,
    onSaveClick: (ProductOffer) -> Unit
) {
    if (offers.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(SensusBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(imageVector = Icons.Default.Storefront, contentDescription = null, tint = SensusTextMuted, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Este comercio aún no tiene ofertas activas", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SensusTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Vuelve más tarde para descubrir sus promociones.", fontSize = 13.sp, color = SensusTextMuted)
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(CATALOG_GRID_COLUMNS),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomPaddingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(offers, key = { it.id }) { offer ->
                StoreCatalogProductCard(
                    offer = offer,
                    onClick = { onProductClick(offer) },
                    isSaved = offer.id in savedOfferIds,
                    onSaveClick = { onSaveClick(offer) }
                )
            }
        }
    }
}
