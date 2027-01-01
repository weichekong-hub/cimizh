package com.cimizh.ime

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ROWS = listOf(
    "qwertyuiop".toList(),
    "asdfghjkl".toList(),
    "zxcvbnm".toList(),
)

@Composable
fun KeyboardScreen(service: CimizhImeService) {
    val colors = MaterialTheme.colorScheme
    val input = service.input
    val candidates = service.candidates
    val preedit = service.preedit

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer),
    ) {
        // ── 候选栏 ──────────────────────────────────
        CandidateBar(candidates, preedit, service)

        // ── 按键区 ──────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            KeyRow(ROWS[0], service) { it }
            KeyRow(ROWS[1], service, modifier = Modifier.padding(horizontal = 14.dp)) { it }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ActionKey("⇧", weight = 1.35f, active = service.shifted) {
                    service.shifted = !service.shifted
                }
                Box(modifier = Modifier.weight(7f)) {
                    KeyRow(ROWS[2], service, innerSpacing = 4.dp) {
                        if (service.shifted) it.uppercaseChar() else it
                    }
                }
                ActionKey("⌫", weight = 1.35f) { service.onBackspace() }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ActionKey("符", weight = 1.2f) { service.symbols = !service.symbols }
                ActionKey("中/英", weight = 1.6f) { service.sendKey(android.view.KeyEvent.KEYCODE_SPACE) }
                ActionKey("123", weight = 1.2f) { service.symbols = true }
                ActionKey("全拼", weight = 1.3f) { service.toggleScheme() }
                ActionKey("⏎", weight = 1.6f, accent = true) {
                    service.pickOrSendEnter()
                }
            }
        }
    }
}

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
            .heightIn(min = 46.dp)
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
        if (candidates.isEmpty()) {
            Text(
                text = if (service.scheme == Scheme.SHUANGPIN) "小鹤双拼" else "全拼",
                color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
        } else {
            LazyRow(
                state = rememberLazyListState(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsIndexed(candidates) { index, c ->
                    val isFirst = index == 0
                    val bg by animateColorAsState(
                        if (isFirst) colors.primaryContainer else Color.Transparent,
                        label = "candBg",
                    )
                    Text(
                        text = c.word,
                        color = if (isFirst) colors.onPrimaryContainer else colors.onSurface,
                        fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = if (isFirst) 18.sp else 17.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .pointerInput(c) { detectTapGestures(onTap = { service.pick(c) }) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<Char>,
    service: CimizhImeService,
    modifier: Modifier = Modifier,
    innerSpacing: androidx.compose.ui.unit.Dp = 5.dp,
    transform: (Char) -> Char = { it },
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(innerSpacing),
    ) {
        for (k in keys) {
            LetterKey(transform(k), weight = 1f) { service.onKey(transform(k)) }
        }
    }
}

@Composable
private fun RowScope.LetterKey(label: Char, weight: Float, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .weight(weight)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerHighest)
            .pointerInput(label) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label.toString(),
            color = colors.onSurface,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RowScope.ActionKey(
    label: String,
    weight: Float,
    active: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val bg = when {
        accent -> colors.primary
        active -> colors.primaryContainer
        else -> colors.secondaryContainer
    }
    val fg = when {
        accent -> colors.onPrimary
        active -> colors.onPrimaryContainer
        else -> colors.onSecondaryContainer
    }
    Box(
        modifier = Modifier
            .weight(weight)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .pointerInput(label, active) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = if (label.length > 1) 15.sp else 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
