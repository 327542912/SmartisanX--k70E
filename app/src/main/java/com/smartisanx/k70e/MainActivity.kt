package com.smartisanx.k70e

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch

private val SmartisanRed = Color(0xFFC62828)
private const val PAGE_SIZE = 20

data class LaunchableApp(val label: String, val packageName: String, val className: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SmartisanLauncher() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartisanLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("smartisanx", 0) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var columns by remember { mutableIntStateOf(prefs.getInt("columns", 4).coerceIn(3, 5)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var pinned by remember {
        mutableStateOf(prefs.getStringSet("dock", emptySet())?.toSet().orEmpty())
    }
    val apps = remember(refreshKey) { loadLaunchableApps(context.packageManager) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val pages = maxOf(1, (filtered.size + PAGE_SIZE - 1) / PAGE_SIZE)
    val pager = rememberPagerState(pageCount = { pages })
    val scope = rememberCoroutineScope()
    val dockApps = apps.filter { pinned.contains(it.packageName) }.take(5)
    val bg = if (dark) Color(0xFF171717) else Color(0xFFF3F1EF)
    val panel = if (dark) Color(0xFF292725) else Color.White
    val primaryText = if (dark) Color(0xFFF5F2EF) else Color(0xFF24211F)
    val secondaryText = if (dark) Color(0xFFAAA39E) else Color(0xFF827B75)

    fun togglePin(app: LaunchableApp) {
        pinned = if (pinned.contains(app.packageName)) pinned - app.packageName else (pinned + app.packageName).toList().takeLast(5).toSet()
        prefs.edit().putStringSet("dock", pinned).apply()
    }
    fun launch(app: LaunchableApp) {
        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFFEF5350)) else lightColorScheme(primary = SmartisanRed)) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("SMARTISAN", color = SmartisanRed, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text(if (showSettings) "偏好设置" else "桌面", color = primaryText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { refreshKey++ }) { Icon(Icons.Default.Refresh, "刷新应用", tint = primaryText) }
                    IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Default.Settings, "设置", tint = primaryText) }
                }

                if (showSettings) {
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("桌面外观", color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("深色模式", color = primaryText, fontWeight = FontWeight.Medium)
                                    Text("仅影响 SmartisanX 桌面", color = secondaryText, fontSize = 12.sp)
                                }
                                Switch(checked = dark, onCheckedChange = {
                                    dark = it
                                    prefs.edit().putBoolean("dark", it).apply()
                                })
                            }
                            Text("桌面图标列数", color = primaryText, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 4, 5).forEach { n ->
                                    FilterChip(selected = columns == n, onClick = {
                                        columns = n
                                        prefs.edit().putInt("columns", n).apply()
                                    }, label = { Text("${n} 列") })
                                }
                            }
                            Text("Dock 栏固定应用（最多 5 个）", color = primaryText, fontWeight = FontWeight.Medium)
                            Text(if (dockApps.isEmpty()) "在桌面长按应用图标，可固定到 Dock" else dockApps.joinToString(" · ") { it.label }, color = secondaryText, fontSize = 13.sp)
                            Text("左右滑动切换桌面分页；长按图标可固定或取消固定。", color = secondaryText, fontSize = 13.sp)
                            Text("将 SmartisanX 设为系统默认主屏幕即可使用。", color = secondaryText, fontSize = 13.sp)
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panel).padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, null, tint = secondaryText)
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(color = primaryText, fontSize = 15.sp),
                            decorationBox = { inner ->
                                if (query.isEmpty()) Text("搜索应用", color = secondaryText, fontSize = 15.sp)
                                inner()
                            }
                        )
                        if (query.isNotEmpty()) Text("清除", color = SmartisanRed, modifier = Modifier.combinedClickable(onClick = { query = "" }, onLongClick = {}))
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (query.isBlank()) "应用" else "搜索结果", color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${filtered.size} 个应用", color = secondaryText, fontSize = 12.sp)
                    }

                    if (filtered.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("没有找到应用", color = secondaryText)
                        }
                    } else {
                        HorizontalPager(
                            state = pager,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            beyondViewportPageCount = 1,
                            key = { it }
                        ) { page ->
                            val pageApps = filtered.drop(page * PAGE_SIZE).take(PAGE_SIZE)
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(pageApps, key = { it.packageName + "/" + it.className }) { app ->
                                    AppTile(
                                        app = app,
                                        dark = dark,
                                        pinned = pinned.contains(app.packageName),
                                        primaryText = primaryText,
                                        onLaunch = { launch(app) },
                                        onTogglePin = { togglePin(app) }
                                    )
                                }
                            }
                        }
                    }

                    if (pages > 1) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), horizontalArrangement = Arrangement.Center) {
                            repeat(pages) { index ->
                                Box(
                                    Modifier.padding(horizontal = 3.dp).size(if (pager.currentPage == index) 7.dp else 5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (pager.currentPage == index) SmartisanRed else secondaryText.copy(alpha = 0.45f))
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }

                    if (dockApps.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(panel).padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dockApps.forEach { app ->
                                Column(
                                    Modifier.weight(1f).combinedClickable(onClick = { launch(app) }, onLongClick = { togglePin(app) }),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppIcon(app, dark)
                                    Text(app.label, color = primaryText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Apps, null, tint = SmartisanRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("简洁 · 高效 · 有序", color = secondaryText, fontSize = 12.sp, letterSpacing = 1.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: LaunchableApp,
    dark: Boolean,
    pinned: Boolean,
    primaryText: Color,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onLaunch, onLongClick = { menu = true })
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            AppIcon(app, dark)
            if (pinned) {
                Box(Modifier.padding(2.dp).size(8.dp).clip(RoundedCornerShape(50)).background(SmartisanRed))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (pinned) "从 Dock 取消固定" else "固定到 Dock") },
                    onClick = { onTogglePin(); menu = false }
                )
                DropdownMenuItem(text = { Text("打开应用") }, onClick = { onLaunch(); menu = false })
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(app.label, color = primaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppIcon(app: LaunchableApp, dark: Boolean) {
    val context = LocalContext.current
    Box(
        Modifier.size(56.dp).clip(RoundedCornerShape(15.dp))
            .background(if (dark) Color(0xFF393633) else Color.White),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { viewContext -> ImageView(viewContext).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(5, 5, 5, 5)
            } },
            update = { imageView ->
                imageView.setImageDrawable(context.packageManager.getApplicationIcon(app.packageName))
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun loadLaunchableApps(pm: PackageManager): List<LaunchableApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            LaunchableApp(info.loadLabel(pm)?.toString() ?: activity.packageName, activity.packageName, activity.name)
        }
        .distinctBy { it.packageName + "/" + it.className }
        .sortedBy { it.label.lowercase() }
}
