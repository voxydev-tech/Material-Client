package dev.materialclient

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Живая реакция кнопки: при наведении слегка вырастает, при нажатии «вдавливается» и пружинит обратно.
 * Только наблюдает за указателем, клики не перехватывает.
 */
fun Modifier.bouncy(hoverScale: Float = 1.04f, pressScale: Float = 0.94f): Modifier = composed {
    var hovered by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed) pressScale else if (hovered) hoverScale else 1f,
        spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "bouncy"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    hovered = event.type != PointerEventType.Exit
                    pressed = event.changes.any { it.pressed }
                }
            }
        }
}

/**
 * Пункт бокового меню. Показывает только значок, пока панель свёрнута (frac = 0), и подпись при раскрытии (frac = 1).
 * Если ownHighlight = true, пункт сам рисует подсветку выбора (для «Настроек» внизу, вне общего скользящего фона).
 */
@androidx.compose.runtime.Composable
fun SidebarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    ownHighlight: Boolean,
    frac: Float,
    accent: androidx.compose.ui.graphics.Color,
    accentSoft: androidx.compose.ui.graphics.Color,
    textMain: androidx.compose.ui.graphics.Color,
    textMuted: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val tint by androidx.compose.animation.animateColorAsState(if (selected) accent else if (hovered) textMain else textMuted, androidx.compose.animation.core.tween(160), label = "navTint")
    val textColor by androidx.compose.animation.animateColorAsState(if (selected || hovered) textMain else textMuted, androidx.compose.animation.core.tween(160), label = "navText")
    val hoverBg by androidx.compose.animation.animateColorAsState(
        if (hovered && !selected) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f) else androidx.compose.ui.graphics.Color.Transparent,
        androidx.compose.animation.core.tween(160), label = "navHover"
    )
    val shift by androidx.compose.animation.core.animateDpAsState(
        if (hovered && !selected) 4.dp else if (selected) 2.dp else 0.dp, androidx.compose.animation.core.tween(180), label = "navShift"
    )
    val iconScale by animateFloatAsState(if (selected) 1.12f else if (hovered) 1.08f else 1f, androidx.compose.animation.core.tween(180), label = "navIcon")
    val own by animateFloatAsState(if (ownHighlight && selected) 1f else 0f, androidx.compose.animation.core.tween(220), label = "navOwn")
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(hoverBg, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .hoverable(source)
            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onClick)
    ) {
        if (ownHighlight) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = own }
                    .background(accentSoft, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .align(androidx.compose.ui.Alignment.CenterStart)
                        .width(4.dp)
                        .height(22.dp)
                        .background(accent, androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                )
            }
        }
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxSize().padding(start = 10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            androidx.compose.material3.Icon(
                icon,
                contentDescription = tr(label),
                tint = tint,
                modifier = Modifier.offset(x = shift).graphicsLayer { scaleX = iconScale; scaleY = iconScale }
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
            androidx.compose.material3.Text(
                tr(label),
                color = textColor,
                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.offset(x = shift).graphicsLayer { alpha = frac }
            )
        }
    }
}

/** Логотип лаунчера: акцентный фон и тёмная «M» из маски. Меняет цвет вместе с темой. */
@androidx.compose.runtime.Composable
fun LogoMark(size: androidx.compose.ui.unit.Dp, accent: androidx.compose.ui.graphics.Color, mask: androidx.compose.ui.graphics.ImageBitmap?) {
    androidx.compose.material3.Surface(
        color = accent,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(size * 0.28f),
        modifier = Modifier.size(size)
    ) {
        if (mask != null) {
            androidx.compose.foundation.Image(bitmap = mask, contentDescription = "Material Client", modifier = Modifier.fillMaxSize())
        }
    }
}

/** Анимация окна: появляется «прыжком» из чуть уменьшенного размера, при закрытии плавно гаснет и сжимается. */
class DialogAnim(val progress: Animatable<Float, AnimationVector1D>, private val scope: CoroutineScope) {
    private var closing = false

    /** Проигрывает закрытие и только потом выполняет [action] (она убирает окно). */
    fun close(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, tween(130))
            action()
            // Если окно после action всё ещё на экране (закрытие не сработало), возвращаем его.
            closing = false
            progress.animateTo(1f, tween(100))
        }
    }

    fun wrap(action: () -> Unit): () -> Unit = { close(action) }
}

@Composable
fun rememberDialogAnim(): DialogAnim {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { progress.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 380f)) }
    return remember { DialogAnim(progress, scope) }
}

fun Modifier.dialogPop(anim: DialogAnim): Modifier = graphicsLayer {
    val v = anim.progress.value
    val sc = 0.88f + 0.12f * v
    scaleX = sc; scaleY = sc
    alpha = v.coerceIn(0f, 1f)
}
