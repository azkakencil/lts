package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.preview.LutPreviewEngine
import com.example.domain.lut.CubeLut
import com.example.domain.model.LutCategory
import com.example.domain.model.LutItem
import com.example.ui.ai.AiChatMessage
import com.example.ui.ai.AiChatRole
import com.example.ui.ai.LutStudioAiUiState
import com.example.ui.theme.GlassEffectMode
import com.example.ui.theme.GlassRimGradient
import com.example.ui.theme.GlassRimGradientDark
import com.example.ui.theme.IosDarkGlassTint
import com.example.ui.theme.LabBlue
import com.example.ui.theme.LabBlueDark
import com.example.ui.theme.LabCoral
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabInkPrimary
import com.example.ui.theme.LabInkSecondary
import com.example.ui.theme.LabViolet
import com.example.ui.theme.LocalGlassMode
import com.example.ui.theme.LocalIsDarkMode
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Floating "LutStudio AI" orb at bottom-right + smooth animated expand-to-chat panel.
 * Supports searching and recommending real LUTs from the user's catalog via Firebase AI Logic.
 */
@Composable
fun BoxScope.LutStudioAiOverlay(
    state: LutStudioAiUiState,
    allLuts: List<LutItem>,
    isIndonesian: Boolean,
    showFab: Boolean,
    fabBottomPadding: Dp,
    previewEngine: LutPreviewEngine,
    lutProvider: suspend (LutItem) -> CubeLut,
    onOpenChat: () -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetryMessage: (AiChatMessage) -> Unit,
    onResetChat: () -> Unit,
    onOpenLut: (String) -> Unit,
    onTryInEditor: (String) -> Unit,
    onApplyExploreFilter: (query: String?, category: LutCategory?) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current

    if (state.isOpen) {
        BackHandler { onCloseChat() }
    }

    // Floating AI Orb Button (Bottom-Right Corner)
    AnimatedVisibility(
        visible = showFab && !state.isOpen,
        enter = if (reduceMotion) fadeIn(tween(120)) else scaleIn(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            initialScale = 0.75f
        ) + fadeIn(tween(180)),
        exit = if (reduceMotion) fadeOut(tween(100)) else scaleOut(
            animationSpec = tween(150),
            targetScale = 0.72f
        ) + fadeOut(tween(140)),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 18.dp, bottom = fabBottomPadding)
    ) {
        LutStudioAiFloatingButton(
            isIndonesian = isIndonesian,
            reduceMotion = reduceMotion,
            onClick = onOpenChat
        )
    }

    // Dimmed Scrim behind open AI chat
    AnimatedVisibility(
        visible = state.isOpen,
        enter = fadeIn(tween(if (reduceMotion) 100 else 220)),
        exit = fadeOut(tween(if (reduceMotion) 80 else 180)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCloseChat
                )
        )
    }

    // Animated Floating Chat Panel morphing from bottom-right
    AnimatedVisibility(
        visible = state.isOpen,
        enter = if (reduceMotion) {
            fadeIn(tween(120))
        } else {
            scaleIn(
                initialScale = 0.25f,
                transformOrigin = TransformOrigin(0.92f, 0.94f),
                animationSpec = tween(210, easing = FastOutSlowInEasing)
            ) + slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = tween(210, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(170))
        },
        exit = if (reduceMotion) {
            fadeOut(tween(100))
        } else {
            scaleOut(
                targetScale = 0.25f,
                transformOrigin = TransformOrigin(0.92f, 0.94f),
                animationSpec = tween(170, easing = FastOutSlowInEasing)
            ) + slideOutVertically(
                targetOffsetY = { it / 6 },
                animationSpec = tween(170, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(150))
        },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomEnd
        ) {
            LutStudioAiChatPanel(
                state = state,
                allLuts = allLuts,
                isIndonesian = isIndonesian,
                reduceMotion = reduceMotion,
                previewEngine = previewEngine,
                lutProvider = lutProvider,
                onClose = onCloseChat,
                onSendMessage = onSendMessage,
                onRetryMessage = onRetryMessage,
                onReset = onResetChat,
                onOpenLut = {
                    onCloseChat()
                    onOpenLut(it)
                },
                onTryInEditor = {
                    onCloseChat()
                    onTryInEditor(it)
                },
                onApplyExploreFilter = { q, cat ->
                    onCloseChat()
                    onApplyExploreFilter(q, cat)
                }
            )
        }
    }
}

@Composable
private fun LutStudioAiFloatingButton(
    isIndonesian: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val glassMode = LocalGlassMode.current
    val isFullGlass = glassMode == GlassEffectMode.FULL
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.92f else 1f,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "ai_fab_press"
    )

    // Single idle breathing animation ONLY in FULL glass mode with motion enabled; static halo otherwise.
    val animateAura = isFullGlass && !reduceMotion
    val auraPulseState = if (animateAura) {
        val transition = rememberInfiniteTransition(label = "ai_fab_aura")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ai_aura_pulse"
        )
    } else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        // Subtle gradient halo (static in LIGHT/OFF/ReduceMotion so idle screens don't redraw continuously)
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    val p = auraPulseState?.value ?: 0f
                    val s = if (animateAura) 1.0f + 0.16f * p else 1.06f
                    scaleX = s
                    scaleY = s
                    alpha = if (animateAura) 0.34f - 0.18f * p else 0.18f
                }
                .background(
                    brush = Brush.linearGradient(listOf(LabCyan, LabBlue, LabViolet)),
                    shape = CircleShape
                )
        )

        // Elevated Liquid Glass Orb Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .then(
                    if (isFullGlass) {
                        Modifier.shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = LabBlue.copy(alpha = 0.24f),
                            spotColor = LabViolet.copy(alpha = 0.30f)
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0A84FF), Color(0xFF3E6BFF), Color(0xFF6E5CE6)),
                        start = Offset.Zero,
                        end = Offset(140f, 140f)
                    )
                )
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                        endY = 70f
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.20f))
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .testTag("lutstudio_ai_fab")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = if (isIndonesian) "Buka LutStudio AI" else "Open LutStudio AI",
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LutStudioAiChatPanel(
    state: LutStudioAiUiState,
    allLuts: List<LutItem>,
    isIndonesian: Boolean,
    reduceMotion: Boolean,
    previewEngine: LutPreviewEngine,
    lutProvider: suspend (LutItem) -> CubeLut,
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetryMessage: (AiChatMessage) -> Unit,
    onReset: () -> Unit,
    onOpenLut: (String) -> Unit,
    onTryInEditor: (String) -> Unit,
    onApplyExploreFilter: (query: String?, category: LutCategory?) -> Unit
) {
    val isDark = LocalIsDarkMode.current
    val inkPrimary = if (isDark) Color(0xFFF5F7FC) else LabInkPrimary
    val inkSecondary = if (isDark) Color(0xFF9EA9BF) else LabInkSecondary
    val panelBg = if (isDark) Color(0xF5121620) else Color(0xF8F5F8FD)
    val cardBg = if (isDark) IosDarkGlassTint.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.90f)
    val borderColor = if (isDark) Color(0x26FFFFFF) else Color(0x160A0E17)
    val rimBrush = if (isDark) GlassRimGradientDark else GlassRimGradient
    val accent = if (isDark) LabBlueDark else LabBlue

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val lutMap = remember(allLuts) { allLuts.associateBy { it.id } }

    LaunchedEffect(state.messages.size, state.isLoading) {
        val total = state.messages.size + if (state.isLoading) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val sendAction = {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty() && !state.isLoading) {
            inputText = ""
            onSendMessage(trimmed)
        }
    }

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = panelBg,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = if (isDark || LocalGlassMode.current != GlassEffectMode.FULL) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .heightIn(max = 640.dp)
            .testTag("lutstudio_ai_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Gradient Header Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val grad = Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF0E2148), Color(0xFF1A2963), Color(0xFF281C58))
                            } else {
                                listOf(Color(0xFF0066E8), Color(0xFF2585FF), Color(0xFF5E5CE6))
                            },
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                        val sheen = Brush.radialGradient(
                            colors = listOf(LabCyan.copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(w * 0.12f, 0f),
                            radius = w * 0.55f
                        )
                        onDrawBehind {
                            drawRect(grad)
                            drawRect(sheen)
                        }
                    }
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.White.copy(alpha = 0.20f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LutStudio AI",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFF5CF2A0), CircleShape)
                            )
                        }
                        Text(
                            text = if (isIndonesian) "Asisten pencari & rekomendasi LUT" else "Smart LUT finder & grading guide",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.testTag("ai_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = if (isIndonesian) "Chat Baru" else "New Chat",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("ai_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isIndonesian) "Tutup LutStudio AI" else "Close LutStudio AI",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Messages Area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.messages.isEmpty() && !state.isLoading) {
                    item {
                        AiWelcomeEmptyState(
                            isIndonesian = isIndonesian,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            accent = accent,
                            onPromptClick = { onSendMessage(it) }
                        )
                    }
                } else {
                    items(state.messages, key = { it.id }, contentType = { it.role::class }) { message ->
                        when (message.role) {
                            AiChatRole.User -> {
                                val timeLabel = remember(message.timestampMillis) {
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
                                }
                                val isFullGlass = LocalGlassMode.current == GlassEffectMode.FULL
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 290.dp)
                                            .then(
                                                if (!isDark && isFullGlass) {
                                                    Modifier.shadow(
                                                        elevation = 2.dp,
                                                        shape = RoundedCornerShape(
                                                            topStart = 22.dp,
                                                            topEnd = 8.dp,
                                                            bottomStart = 22.dp,
                                                            bottomEnd = 22.dp
                                                        ),
                                                        ambientColor = LabBlue.copy(alpha = 0.16f),
                                                        spotColor = LabViolet.copy(alpha = 0.20f)
                                                    )
                                                } else Modifier
                                            )
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 22.dp,
                                                    topEnd = 8.dp,
                                                    bottomStart = 22.dp,
                                                    bottomEnd = 22.dp
                                                )
                                            )
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF0A84FF), Color(0xFF3E6BFF), LabViolet)
                                                )
                                            )
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                                                    endY = 48f
                                                )
                                            )
                                            .border(
                                                width = 0.8.dp,
                                                color = Color.White.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(
                                                    topStart = 22.dp,
                                                    topEnd = 8.dp,
                                                    bottomStart = 22.dp,
                                                    bottomEnd = 22.dp
                                                )
                                            )
                                            .padding(horizontal = 15.dp, vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 20.sp
                                            ),
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = inkSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                            }

                            AiChatRole.Assistant -> {
                                val clipboard = LocalClipboardManager.current
                                var copied by remember(message.id) { mutableStateOf(false) }
                                LaunchedEffect(copied) {
                                    if (copied) {
                                        delay(1600L)
                                        copied = false
                                    }
                                }
                                val timeLabel = remember(message.timestampMillis) {
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
                                }
                                val recommended = remember(message.recommendedLutIds, lutMap) {
                                    message.recommendedLutIds.mapNotNull { lutMap[it] }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 8.dp,
                                            topEnd = 22.dp,
                                            bottomStart = 22.dp,
                                            bottomEnd = 22.dp
                                        ),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.widthIn(max = 350.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .background(
                                                                accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                                                CircleShape
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = accent,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "LutStudio AI",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.1.sp
                                                        ),
                                                        color = accent
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = timeLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = inkSecondary.copy(alpha = 0.65f)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                val clean = message.text.replace("**", "")
                                                                clipboard.setText(AnnotatedString(clean))
                                                                copied = true
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                            contentDescription = if (isIndonesian) "Salin pesan" else "Copy message",
                                                            tint = if (copied) Color(0xFF34C759) else inkSecondary.copy(alpha = 0.72f),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            AiRichMessageText(
                                                rawText = message.text,
                                                inkPrimary = inkPrimary,
                                                inkSecondary = inkSecondary,
                                                accent = accent,
                                                isDark = isDark
                                            )
                                        }
                                    }

                                    // Recommended LUT Cards Carousel
                                    if (recommended.isNotEmpty()) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(end = 6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(recommended, key = { it.id }) { lut ->
                                                AiRecommendedLutCard(
                                                    item = lut,
                                                    isIndonesian = isIndonesian,
                                                    cardBg = cardBg,
                                                    borderColor = borderColor,
                                                    inkPrimary = inkPrimary,
                                                    inkSecondary = inkSecondary,
                                                    accent = accent,
                                                    previewEngine = previewEngine,
                                                    lutProvider = { lutProvider(lut) },
                                                    onOpen = { onOpenLut(lut.id) },
                                                    onTry = { onTryInEditor(lut.id) }
                                                )
                                            }
                                        }
                                    }

                                    // Quick Jump to Explore Tab with Search Filter
                                    if (!message.searchQuery.isNullOrBlank() || message.suggestedCategory != null) {
                                        Surface(
                                            onClick = {
                                                onApplyExploreFilter(message.searchQuery, message.suggestedCategory)
                                            },
                                            shape = CircleShape,
                                            color = accent.copy(alpha = if (isDark) 0.18f else 0.10f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("ai_explore_filter_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                val filterLabel = message.suggestedCategory?.label(isIndonesian)
                                                    ?: message.searchQuery.orEmpty()
                                                Text(
                                                    text = if (isIndonesian) "Buka \"$filterLabel\" di LUTs" else "Filter \"$filterLabel\" in LUTs",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AiChatRole.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = LabCoral.copy(alpha = if (isDark) 0.18f else 0.10f),
                                    border = BorderStroke(1.dp, LabCoral.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = LabCoral,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = message.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = inkPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (!message.failedPrompt.isNullOrBlank()) {
                                            Surface(
                                                onClick = { onRetryMessage(message) },
                                                shape = CircleShape,
                                                color = LabCoral.copy(alpha = 0.16f),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = null,
                                                        tint = LabCoral,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = if (isIndonesian) "Coba Lagi" else "Retry",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = LabCoral
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item(key = "ai_loading_bubble") {
                        AiThinkingBubble(
                            isIndonesian = isIndonesian,
                            hasStreamActivity = state.hasStreamActivity,
                            reduceMotion = reduceMotion,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            inkSecondary = inkSecondary,
                            accent = accent
                        )
                    }
                }
            }

            // Input Composer Bar
            Surface(
                color = if (isDark) Color(0xFF181D29) else Color.White,
                border = BorderStroke(1.dp, borderColor),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .background(
                                color = if (isDark) Color(0xFF232A3B) else Color(0xFFF0F4FA),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = if (isIndonesian) "Carikan LUT untuk cinematic..." else "Ask for cinematic LUTs...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                color = inkPrimary,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendAction() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_chat_input")
                        )
                    }

                    val canSend = inputText.isNotBlank() && !state.isLoading
                    Surface(
                        onClick = sendAction,
                        enabled = canSend,
                        shape = CircleShape,
                        color = if (canSend) accent else (if (isDark) Color(0xFF2A3142) else Color(0xFFDCE3F0)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isIndonesian) "Kirim pesan" else "Send message",
                                tint = if (canSend) Color.White else inkSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiWelcomeEmptyState(
    isIndonesian: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    cardBg: Color,
    borderColor: Color,
    accent: Color,
    onPromptClick: (String) -> Unit
) {
    val suggestions = if (isIndonesian) {
        listOf(
            "Carikan LUT yang cocok untuk cinematic",
            "LUT natural aesthetic buat portrait",
            "Warna moody buat foto malam",
            "LUT hangat seperti golden hour"
        )
    } else {
        listOf(
            "Find LUTs that fit a cinematic look",
            "Natural aesthetic LUT for portraits",
            "Moody tones for night street photos",
            "Warm golden hour travel LUT"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(
                    brush = Brush.linearGradient(
                        listOf(LabBlue.copy(alpha = 0.18f), LabViolet.copy(alpha = 0.22f))
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(30.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isIndonesian) "Halo! Saya LutStudio AI" else "Hi! I'm LutStudio AI",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = inkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isIndonesian) {
                    "Ceritakan suasana foto atau video Anda, saya bantu carikan LUT terbaik dari koleksi."
                } else {
                    "Describe your scene or mood and I'll pick the best matching LUTs from your catalog."
                },
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            suggestions.forEach { prompt ->
                Surface(
                    onClick = { onPromptClick(prompt) },
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiRecommendedLutCard(
    item: LutItem,
    isIndonesian: Boolean,
    cardBg: Color,
    borderColor: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    accent: Color,
    previewEngine: LutPreviewEngine,
    lutProvider: suspend () -> CubeLut,
    onOpen: () -> Unit,
    onTry: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .width(154.dp)
            .testTag("ai_lut_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box {
                LutPreviewThumbnail(
                    item = item,
                    previewEngine = previewEngine,
                    lutProvider = lutProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    maxWidth = 260
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${item.recommendedIntensity}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.category.label(isIndonesian),
                style = MaterialTheme.typography.labelSmall,
                color = inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                onClick = onTry,
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isIndonesian) "Coba" else "Try",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AiThinkingBubble(
    isIndonesian: Boolean,
    hasStreamActivity: Boolean,
    reduceMotion: Boolean,
    cardBg: Color,
    borderColor: Color,
    inkSecondary: Color,
    accent: Color
) {
    val dotPhase = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "ai_thinking")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dot_phase"
        ).value
    } else 1.5f

    Surface(
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { idx ->
                    val active = ((dotPhase - idx + 3f) % 3f) < 1.2f
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                color = accent.copy(alpha = if (active) 1f else 0.28f),
                                shape = CircleShape
                            )
                    )
                }
            }
            Text(
                text = when {
                    hasStreamActivity && isIndonesian -> "Menyusun rekomendasi LUT…"
                    hasStreamActivity -> "Preparing LUT picks…"
                    isIndonesian -> "LutStudio AI sedang mencari LUT terbaik…"
                    else -> "LutStudio AI is finding the best LUTs…"
                },
                style = MaterialTheme.typography.labelMedium,
                color = inkSecondary
            )
        }
    }
}

/**
 * Renders AI message text with rich bold highlights, styled bullet items,
 * and tinted Tip callouts so recommendations feel crisp and easy to scan.
 */
@Composable
private fun AiRichMessageText(
    rawText: String,
    inkPrimary: Color,
    inkSecondary: Color,
    accent: Color,
    isDark: Boolean
) {
    val lines = remember(rawText) {
        rawText.replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        lines.forEach { line ->
            when {
                line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ") -> {
                    val content = line.substring(2).trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .background(accent, CircleShape)
                        )
                        Text(
                            text = parseBoldMarkdown(content, inkPrimary),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 19.5.sp
                            ),
                            color = inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                line.startsWith("Tip:", ignoreCase = true) ||
                    line.startsWith("Tips:", ignoreCase = true) ||
                    line.startsWith("Tip Pro:", ignoreCase = true) ||
                    line.startsWith("Saran:", ignoreCase = true) -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = if (isDark) 0.14f else 0.08f),
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = parseBoldMarkdown(line, inkPrimary),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                ),
                                color = inkPrimary.copy(alpha = 0.90f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = parseBoldMarkdown(line, inkPrimary),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        ),
                        color = inkPrimary
                    )
                }
            }
        }
    }
}

private fun parseBoldMarkdown(text: String, boldColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            val startBold = text.indexOf("**", idx)
            if (startBold == -1) {
                append(text.substring(idx))
                break
            }
            if (startBold > idx) {
                append(text.substring(idx, startBold))
            }
            val endBold = text.indexOf("**", startBold + 2)
            if (endBold == -1) {
                append(text.substring(startBold))
                break
            }
            val boldContent = text.substring(startBold + 2, endBold)
            val pushStart = length
            append(boldContent)
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = boldColor
                ),
                start = pushStart,
                end = length
            )
            idx = endBold + 2
        }
    }
}
