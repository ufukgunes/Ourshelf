package com.ourshelf.app.ui.together

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ourshelf.app.resources.Res
import com.ourshelf.app.resources.action_back
import com.ourshelf.app.resources.match_back_to_shelf
import com.ourshelf.app.resources.match_discover
import com.ourshelf.app.resources.match_done_body
import com.ourshelf.app.resources.match_done_title
import com.ourshelf.app.resources.match_everyone_wants
import com.ourshelf.app.resources.match_failed
import com.ourshelf.app.resources.match_from_member
import com.ourshelf.app.resources.match_its_a_match
import com.ourshelf.app.resources.match_keep_going
import com.ourshelf.app.resources.match_like
import com.ourshelf.app.resources.match_pass
import com.ourshelf.app.resources.search_retry
import com.ourshelf.app.resources.shared_match
import com.ourshelf.app.ui.components.ConfettiBurst
import com.ourshelf.app.ui.components.Poster
import com.ourshelf.app.ui.components.formatLength
import com.ourshelf.app.ui.components.labelRes
import com.ourshelf.app.ui.motion.rememberHaptics
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

private val LikeColor = Color(0xFF2E9E6B)
private val PassColor = Color(0xFFD9534F)

/** Kartın genişliğinin bu oranından fazla sürüklenirse kaydırma kabul edilir. */
private const val SWIPE_THRESHOLD = 0.28f

@Composable
fun MatchRoute(onBack: () -> Unit, viewModel: MatchViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MatchScreen(
        state = state,
        onBack = onBack,
        onSwipe = viewModel::swipe,
        onDismissMatch = viewModel::dismissMatch,
        onRetry = viewModel::load,
    )
}

@Composable
fun MatchScreen(
    state: MatchUiState,
    onBack: () -> Unit,
    onSwipe: (MatchCard, Boolean) -> Unit,
    onDismissMatch: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.shared_match))
                        if (state.shelfName.isNotEmpty()) {
                            Text(
                                state.shelfName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).navigationBarsPadding()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.failed -> Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.match_failed), textAlign = TextAlign.Center)
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.search_retry)) }
                }
                state.deck.isEmpty() -> DeckFinished(state.matchCount, onBack, Modifier.align(Alignment.Center))
                else -> Deck(state.deck, onSwipe)
            }

            state.matchedTitle?.let { title ->
                MatchCelebration(title = title, trigger = state.matchCount, onDismiss = onDismissMatch)
            }
        }
    }
}

@Composable
private fun Deck(deck: List<MatchCard>, onSwipe: (MatchCard, Boolean) -> Unit) {
    val top = deck.first()
    val next = deck.getOrNull(1)
    // Her kart kendi sürükleme durumuyla başlar.
    key(top.key) {
        val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val scope = rememberCoroutineScope()
        val haptics = rememberHaptics()
        var widthPx by remember { mutableFloatStateOf(1f) }
        var flung by remember { mutableStateOf(false) }

        fun fling(like: Boolean) {
            if (flung) return
            flung = true
            scope.launch {
                offset.animateTo(Offset(if (like) widthPx * 1.6f else -widthPx * 1.6f, offset.value.y), tween(220))
                haptics.tick()
                onSwipe(top, like)
            }
        }

        fun settle() {
            if (abs(offset.value.x) > widthPx * SWIPE_THRESHOLD) {
                fling(offset.value.x > 0)
            } else {
                scope.launch { offset.animateTo(Offset.Zero, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
            }
        }

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) },
                contentAlignment = Alignment.Center,
            ) {
                // Poster 2:3; kart, başlık ve açıklama için altta yer bırakacak kadar küçülür.
                val posterWidth = minOf(maxWidth * 0.7f, (maxHeight - 150.dp) * (2f / 3f)).coerceAtLeast(120.dp)
                if (next != null) {
                    CardFace(
                        card = next,
                        posterWidth = posterWidth,
                        swipeProgress = { 0f },
                        modifier = Modifier.graphicsLayer {
                            scaleX = 0.94f
                            scaleY = 0.94f
                            alpha = 0.6f
                        },
                    )
                }
                CardFace(
                    card = top,
                    posterWidth = posterWidth,
                    swipeProgress = { (offset.value.x / (widthPx * SWIPE_THRESHOLD)).coerceIn(-1f, 1f) },
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectDragGestures(onDragEnd = ::settle, onDragCancel = ::settle) { change, drag ->
                                change.consume()
                                if (!flung) scope.launch { offset.snapTo(offset.value + drag) }
                            }
                        }
                        .graphicsLayer {
                            translationX = offset.value.x
                            translationY = offset.value.y * 0.3f
                            rotationZ = offset.value.x / widthPx * 14f
                        },
                )
            }

            Text(
                top.shelfItem?.let { stringResource(Res.string.match_from_member, it.addedByName) }
                    ?: stringResource(Res.string.match_discover),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilledTonalButton(onClick = { fling(false) }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.match_pass), style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = { fling(true) }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Filled.Favorite, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.match_like), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** [swipeProgress]: -1 (tam sola) .. 1 (tam sağa); "VARIM / PAS" damgasının görünürlüğünü belirler. */
@Composable
private fun CardFace(
    card: MatchCard,
    posterWidth: androidx.compose.ui.unit.Dp,
    swipeProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val result = card.result
    Column(
        modifier
            .width(posterWidth + 32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            Poster(
                title = result.title,
                type = result.mediaType,
                model = result.posterUrl,
                modifier = Modifier.width(posterWidth),
                cornerRadius = 16.dp,
            )
            SwipeStamp(stringResource(Res.string.match_like), LikeColor, Modifier.align(Alignment.TopStart).padding(12.dp)) {
                swipeProgress().coerceAtLeast(0f)
            }
            SwipeStamp(stringResource(Res.string.match_pass), PassColor, Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                (-swipeProgress()).coerceAtLeast(0f)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            result.title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(
                stringResource(result.mediaType.labelRes),
                result.releaseYear?.toString(),
                result.lengthValue?.let { formatLength(result.mediaType, it) },
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        result.overview?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SwipeStamp(text: String, color: Color, modifier: Modifier, alpha: () -> Float) {
    Text(
        text.uppercase(),
        color = color,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        modifier = modifier
            .graphicsLayer { this.alpha = alpha() }
            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .border(3.dp, color, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

@Composable
private fun DeckFinished(matchCount: Int, onBack: () -> Unit, modifier: Modifier) {
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🎉", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.match_done_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(Res.string.match_done_body, matchCount),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text(stringResource(Res.string.match_back_to_shelf)) }
    }
}

@Composable
private fun MatchCelebration(title: String, trigger: Int, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    LaunchedEffect(trigger) { haptics.confirm() }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurst(trigger = trigger, modifier = Modifier.fillMaxSize())
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(Res.string.match_its_a_match),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.match_everyone_wants, title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onDismiss) { Text(stringResource(Res.string.match_keep_going)) }
        }
    }
}
