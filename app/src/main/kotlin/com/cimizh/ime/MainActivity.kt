package com.cimizh.ime

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ImeTheme {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                    SetupScreen(onOpenImeSettings = { openImeSettings() })
                }
            }
        }
    }

    private fun openImeSettings() {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
    }
}

@Composable
private fun SetupScreen(onOpenImeSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 标题
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                GeoMark(Modifier.fillMaxSize(), colors.primary)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("cimizh", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Text("双拼 · 全拼 · 大字库输入法", fontSize = 13.sp, color = colors.onSurfaceVariant)
            }
        }

        // 启用步骤
        StepCard(
            title = "第一步：启用 cimizh",
            body = "打开系统输入法设置，勾选 cimizh 输入法。",
            buttonText = "打开输入法设置",
            onClick = onOpenImeSettings,
        )
        StepCard(
            title = "第二步：切换键盘",
            body = "在任意输入框调出键盘后，点击输入框小键盘图标或底部切换按钮，选择 cimizh。",
            buttonText = null,
            onClick = {},
        )

        // 特性
        Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("输入方案", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.onSurface)
                Feature("小鹤双拼", "每音节两键，如 ni→ni、nih→n'h")
                Feature("全拼", "完整拼音输入，支持前缀补全")
                Spacer(Modifier.height(4.dp))
                Text("字库", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.onSurface)
                Feature("大字库", "内置约 2.6 万汉字、34 万词条")
            }
        }

        Text(
            "Material 3 Expressive 风格界面",
            fontSize = 12.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun StepCard(title: String, body: String, buttonText: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.onSurface)
            Text(body, fontSize = 13.sp, color = colors.onSurfaceVariant)
            if (buttonText != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onClick) { Text(buttonText) }
            }
        }
    }
}

@Composable
private fun Feature(name: String, desc: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.primary),
        )
        Spacer(Modifier.width(10.dp))
        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
        Spacer(Modifier.width(8.dp))
        Text(desc, fontSize = 12.sp, color = colors.onSurfaceVariant)
    }
}

/** 抽象几何标志：圆 + 三角 + 方块的组合 */
@Composable
private fun GeoMark(modifier: Modifier = Modifier, color: Color) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = color,
            radius = w * 0.30f,
            center = androidx.compose.ui.geometry.Offset(w * 0.40f, h * 0.42f),
        )
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.52f, h * 0.60f)
            lineTo(w * 0.90f, h * 0.88f)
            lineTo(w * 0.46f, h * 0.92f)
            close()
        }
        drawPath(path, color.copy(alpha = 0.55f))
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.60f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.24f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
        )
    }
}
