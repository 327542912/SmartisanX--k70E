package com.smartisanx.k70e

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.draw.clip

private val SmartisanRed = Color(0xFFC62828)

data class LaunchableApp(val label: String, val packageName: String, val className: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SmartisanLauncher() }
    }
}

@Composable
private fun SmartisanLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("smartisanx", 0) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var columns by remember { mutableIntStateOf(prefs.getInt("columns", 4).coerceIn(3, 5)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val apps = remember(refreshKey) { loadLaunchableApps(context.packageManager) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val bg = if (dark) Color(0xFF171717) else Color(0xFFF4F4F4)
    val panel = if (dark) Color(0xFF252525) else Color.White
    val primaryText = if (dark) Color(0xFFF4F4F4) else Color(0xFF222222)
    val secondaryText = if (dark) Color(0xFFAAAAAA) else Color(0xFF777777)

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFFEF5350)) else lightColorScheme(primary = SmartisanRed)) {
        Surface(modifier = Modifier.fillMaxSize(), color = bg) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SMARTISAN", color = SmartisanRed, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text(if (showSettings) "偏好设置" else "桌面", color = primaryText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { refreshKey++ }) { Icon(Icons.Default.Refresh, "刷新应用", tint = primaryText) }
                    IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Default.Settings, "设置", tint = primaryText) }
                }

                if (showSettings) {
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("外观", color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                            Text("图标列数", color = primaryText, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 4, 5).forEach { n ->
                                    FilterChip(selected = columns == n, onClick = {
                                        columns = n
                                        prefs.edit().putInt("columns", n).apply()
                                    }, label = { Text("${n} 列") })
                                }
                            }
                            Text("提示：返回桌面设置中将 SmartisanX 设为默认主屏幕，即可作为启动器使用。", color = secondaryText, fontSize = 13.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panel).padding(horizontal = 14.dp, vertical = 13.dp),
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
                        if (query.isNotEmpty()) Text("清除", color = SmartisanRed, modifier = Modifier.clickable { query = "" })
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("全部应用", color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${filtered.size} 个应用", color = secondaryText, fontSize = 12.sp)
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Text("没有找到应用", color = secondaryText)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filtered, key = { it.packageName + "/" + it.className }) { app ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                            if (intent != null) context.startActivity(intent)
                                        }.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp))
                                            .background(if (dark) Color(0xFF383838) else Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AndroidView(
                                            factory = { viewContext ->
                                                ImageView(viewContext).apply {
                                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                                    setPadding(5, 5, 5, 5)
                                                }
                                            },
                                            update = { imageView ->
                                                imageView.setImageDrawable(
                                                    context.packageManager.getApplicationIcon(app.packageName)
                                                )
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Text(app.label, color = primaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Apps, null, tint = SmartisanRed, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("简洁 · 高效 · 有序", color = secondaryText, fontSize = 12.sp, letterSpacing = 1.sp)
                    }
                }
            }
        }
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
