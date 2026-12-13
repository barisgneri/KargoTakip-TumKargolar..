package com.barisproduction.kargo.ui.cargoList

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.barisproduction.kargo.common.extensions.collectWithLifecycle
import com.barisproduction.kargo.common.extensions.toRelativeTime
import com.barisproduction.kargo.ui.cargoList.CargoListContract.UiAction
import com.barisproduction.kargo.ui.cargoList.CargoListContract.UiEffect
import com.barisproduction.kargo.ui.cargoList.CargoListContract.UiState
import com.barisproduction.kargo.ui.components.AnimAddCargoFAB
import com.barisproduction.kargo.ui.components.LoadingBar
import com.barisproduction.kargo.ui.theme.KargoTheme
import com.barisproduction.kargo.ui.theme.spacing
import kargotakiptumkargolar.composeapp.generated.resources.Res
import kargotakiptumkargolar.composeapp.generated.resources.add_new_cargo
import kargotakiptumkargolar.composeapp.generated.resources.empty_cargo_subtitle
import kargotakiptumkargolar.composeapp.generated.resources.empty_cargo_title
import kargotakiptumkargolar.composeapp.generated.resources.no_date_info
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.barisproduction.kargo.domain.model.CargoModel
import com.barisproduction.kargo.ui.cargoList.components.CargoItemCard
import com.barisproduction.kargo.ui.cargoList.components.CargoListAppBar
import com.barisproduction.kargo.ui.cargoList.components.DeleteConfirmationDialog
import com.barisproduction.kargo.ui.cargoList.components.RatingDialog
import com.barisproduction.kargo.ui.cargoList.components.SwipeableCargoCard
import com.barisproduction.kargo.ui.splash.SplashScreenPreviewProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.ui.tooling.preview.PreviewParameter
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun CargoListScreen(
    uiState: UiState,
    uiEffect: Flow<UiEffect>,
    onAction: (UiAction) -> Unit,
    navActions: CargoListNavActions
) {
    val uriHandler = LocalUriHandler.current

    uiEffect.collectWithLifecycle {
        when (it) {
            is UiEffect.ShowError -> {}

            is UiEffect.NavigateToAddNewCargo -> navActions.addNewCargoNavigation()

            is UiEffect.NavigateToSettings -> navActions.navigateToSettings()

            is UiEffect.NavigateToTracking -> navActions.navigateToTracking(
                it.parcelName,
                it.trackingNumber
            )

            is UiEffect.NavigateToEdit -> navActions.navigateToEdit(
                it.parcelName,
                it.trackingNumber,
                it.cargoName
            )

            is UiEffect.OpenUrl -> uriHandler.openUri(it.url)
        }
    }

    if (uiState.showReviewDialog) {
        RatingDialog(onAction = onAction, selectedRating = uiState.selectedRating)
    }
    if (uiState.showDeleteConfirmationDialog) {
        DeleteConfirmationDialog(onAction = onAction)
    }
    var hasPlayedSwipeHint by rememberSaveable { mutableStateOf(false) }

    when {
        uiState.isLoading -> LoadingBar()
        else -> CargoListContent(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            hasPlayedSwipeHint = hasPlayedSwipeHint,
            onSwipeHintStarted = { hasPlayedSwipeHint = true },
            onAction = onAction,
        )
    }

}

@Composable
fun CargoListContent(
    modifier: Modifier = Modifier,
    uiState: UiState,
    hasPlayedSwipeHint: Boolean = true,
    onSwipeHintStarted: () -> Unit = {},
    onAction: (UiAction) -> Unit,
) {
    Scaffold(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        topBar = { CargoListAppBar(onSettingsClick = { onAction(UiAction.OnSettingsClick) }) },
        floatingActionButton = {
            AnimAddCargoFAB(onClick = {
                onAction(UiAction.AddNewCargo)
            })
        }) { innerPadding ->
        CargoList(
            modifier = Modifier.padding(innerPadding),
            cargoList = uiState.list,
            hasPlayedSwipeHint = hasPlayedSwipeHint,
            onSwipeHintStarted = onSwipeHintStarted,
            onAction = onAction
        )

    }
}

@Composable
fun CargoList(
    modifier: Modifier = Modifier,
    cargoList: List<CargoModel>,
    hasPlayedSwipeHint: Boolean = true,
    onSwipeHintStarted: () -> Unit = {},
    onAction: (UiAction) -> Unit
) {
    if (cargoList.isEmpty()) {
        EmptyCargoView(modifier = modifier, onAction = onAction)
    } else {
        val listState = rememberLazyListState()
        var revealedTrackNo by remember { mutableStateOf<String?>(null) }
        var activeSwipeHint by remember { mutableStateOf(false) }

        LaunchedEffect(cargoList.isNotEmpty()) {
            if (cargoList.isNotEmpty() && !hasPlayedSwipeHint) {
                onSwipeHintStarted()
                activeSwipeHint = true
                delay(2500.milliseconds)
                activeSwipeHint = false
            }
        }

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                if (revealedTrackNo != null) {
                    revealedTrackNo = null
                }
                if (activeSwipeHint) {
                    activeSwipeHint = false
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            itemsIndexed(cargoList, key = { _, cargo -> cargo.trackNo }) { index, cargo ->
                val isRevealed = revealedTrackNo == cargo.trackNo
                val peekDelayMillis = 500L + (index.coerceAtMost(6) * 85L)
                SwipeableCargoCard(
                    isRevealed = isRevealed,
                    playPeekHint = activeSwipeHint,
                    peekDelayMillis = peekDelayMillis,
                    onExpanded = {
                        activeSwipeHint = false
                        revealedTrackNo = cargo.trackNo
                    },
                    onCollapsed = {
                        if (revealedTrackNo == cargo.trackNo) {
                            revealedTrackNo = null
                        }
                    },
                    onSwipeStart = {
                        activeSwipeHint = false
                        if (revealedTrackNo != cargo.trackNo) {
                            revealedTrackNo = null
                        }
                    },
                    onEditClick = {
                        onAction(
                            UiAction.EditCargo(
                                cargo.parcelName,
                                cargo.trackNo,
                                cargo.cargoName ?: ""
                            )
                        )
                    },
                    onDeleteClick = {
                        onAction(UiAction.RequestDelete(trackNo = cargo.trackNo))
                    }
                ) { isCardOpen, collapse ->
                    cargo.apply {
                        CargoItemCard(
                            title = cargoName,
                            trackingNumber = trackNo,
                            courierName = parcelName,
                            imageUrl = logo,
                            dateAdded = createdAt?.toRelativeTime() ?: stringResource(Res.string.no_date_info),
                            onClick = {
                                if (isCardOpen) {
                                    collapse()
                                } else {
                                    onAction(UiAction.NavigateToTracking(parcelName, trackNo))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyCargoView(
    modifier: Modifier = Modifier,
    onAction: (UiAction) -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(spacing.large)
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(spacing.medium))
            Text(
                text = stringResource(Res.string.empty_cargo_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(spacing.small))
            Text(
                text = stringResource(Res.string.empty_cargo_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(spacing.large))
            Button(
                onClick = { onAction(UiAction.AddNewCargo) },
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(spacing.small))
                Text(text = stringResource(Res.string.add_new_cargo))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CargoListPreview(@PreviewParameter(SplashScreenPreviewProvider::class) uiState: UiState) {
    KargoTheme {
        CargoListScreen(
            uiState = uiState,
            uiEffect = emptyFlow(),
            onAction = {},
            navActions = CargoListNavActions.default
        )
    }

}