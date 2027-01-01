package com.cimizh.ime

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ROW1 = "qwertyuiop".toList()
private val ROW2 = "asdfghjkl".toList()
private val ROW3 = "zxcvbnm".toList()

private val SYMBOL_ROWS = listOf(
    "，。？！：；、（）「」".toList(),
    "@#¥%&*+-=_~<>.".toList(),
    "1234567890".toList(),
)

@Composable
fun KeyboardScreen(service: CimizhImeService) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer),
    ) {
        CandidateBar(service.candidates, service.preedit, service)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (service.page == Page.SYMBOLS) {
                SymbolPage(service)
            } else {
                LetterPage(service)
            }
        }
    }
}

// ── 字母页 ──────────────────────────────────────────────────

@Composable
private fun LetterPage(service: CimizhImeService) {
    val shift = service.shifted && !service.chinese
    KeyRow(ROW1) { service.onKey(transform(it, shift)) }
    KeyRow(ROW2, modifier = Modifier.padding(horizontal = 14.dp)) {
        service.onKey(transform(it, shift))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeyButton(label = "⇧", weight = 1.35f, active = shift) { service.shifted = !service.shifted }
        Box(Modifier.weight(7f)) {
            KeyRow(ROW3, spacing = 4.dp) { service.onKey(transform(it, shift)) }
        }
        KeyButton(label = "⌫", weight = 1.35f) { service.onBackspace() }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeyButton("符", weight = 1.15f) { service.toggleSymbols() }
        KeyButton(
            label = if (service.chinese) "中/英" else "EN",
            weight = 1.3f,
            active = !service.chinese,
        ) { service.toggleLanguage() }
        KeyButton("空格", weight = 4.4f) { service.onSpace() }
        KeyButton(
            label = if (service.scheme == Scheme.SHUANGPIN) "双拼" else "全拼",
            weight = 1.3f,
        ) { service.toggleScheme() }
        KeyButton("⏎", weight = 1.45f, accent = true) { service.pickOrSendEnter() }
    }
}

private fun transform(c: Char, shift: Boolean): Char = if (shift) c.uppercaseChar() else c

// ── 符号页 ──────────────────────────────────────────────────

@Composable
private fun SymbolPage(service: CimizhImeService) {
    for (row in SYMBOL_ROWS) {
        KeyRow(row) { service.commitSymbol(it) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeyButton("返回", weight = 1.5f) { service.toggleSymbols() }
        KeyButton("空格", weight = 4.f) { service.onSpace() }
        KeyButton("⌫", weight = 1.3f) { service.onBackspace() }
        KeyButton("⏎", weight = 1.3f, accent = true) { service.sendKey(KeyEvent.KEYCODE_ENTER) }
    }
}

// ── 候选栏 ─────────────────────────────────────────────────

@Composable
private fun CandidateBar(
    candidates: List<Candidate>,
    preedit: String,
    service: CimizhImeService,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (preedit.isNotEmpty()) {
            Text(
                text = preedit,
                color = colors.onSurfaceVariant,
                fontSize = 14.sp,
                maxLines = 1,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        when {
            candidates.isNotEmpty() -> LazyRow(
                state = rememberLazyListState(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsIndexed(candidates) { index, c ->
                    val first = index == 0
                    Text(
                        text = c.word,
                        color = if (first) colors.onPrimaryContainer else colors.onSurface,
                        fontWeight = if (first) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = if (first) 18.sp else 17.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(if (first) 16.dp else 12.dp))
                            .background(if (first) colors.primaryContainer else Color.Transparent)
                            .pointerInput(c) { detectTapGestures(onTap = { service.pick(c) }) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
            else -> Text(
                text = when {
                    !service.chinese -> "英文"
                    service.scheme == Scheme.SHUANGPIN -> "小鹤双拼"
                    else -> "全拼"
                },
                color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
        }
    }
}

// ── 按键 ────────────────────────────────────────────────────

@Composable
private fun KeyRow(
    keys: List<Char>,
    modifier: Modifier = Modifier,
    spacing: Dp = 5.dp,
    onClick: (Char) -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        for (k in keys) {
            KeyButton(label = k.toString(), weight = 1f) { onClick(k) }
        }
    }
}

/** 按键：按下时圆角收紧（MD3E 形状形变）+ 轻微缩小 */
@Composable
private fun RowScope.KeyButton(
    label: String,
    weight: Float,
    active: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
        label = "keyScale",
    )
    val corner by animateFloatAsState(
        targetValue = if (pressed) 26f else 15f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 900f),
        label = "keyCorner",
    )
    val bg = when {
        accent -> colors.primary
        active -> colors.primaryContainer
        else -> colors.surfaceContainerHighest
    }
    val fg = when {
        accent -> colors.onPrimary
        active -> colors.onPrimaryContainer
        else -> colors.onSurface
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner.dp))
            .background(bg)
            .pointerInput(label, active) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = if (label.length > 1) 15.sp else 19.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
