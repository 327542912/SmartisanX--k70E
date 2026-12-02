package com.smartisanx.k70e

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.PendingIntent
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.app.ActivityOptions
import android.widget.Toast
import android.os.Bundle
import android.os.Build
import java.util.Calendar
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
        val selectedText = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2001) }
        setContent { SmartisanLauncher(selectedText) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartisanLauncher(initialText: String = "") {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("smartisanx", 0) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(if (initialText.isNotBlank()) "bigbang" else "") }
    var bigBangText by remember { mutableStateOf(initialText) }
    var capsuleDraft by remember { mutableStateOf("") }
    var capsuleCategory by remember { mutableStateOf("灵感") }
    var capsuleFilter by remember { mutableStateOf("全部") }
    var capsuleItems by remember { mutableStateOf(prefs.getString("capsules", "").orEmpty().split("\u001F").filter { it.isNotBlank() }) }
    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var columns by remember { mutableIntStateOf(prefs.getInt("columns", 4).coerceIn(3, 5)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var appOrder by remember { mutableStateOf(prefs.getString("appOrder", "").orEmpty().split("|").filter { it.isNotBlank() }) }
    var folderGroups by remember { mutableStateOf(prefs.getString("folders", "").orEmpty().split(";").filter { it.contains(":") }.associate { row -> val p = row.split(":", limit = 2); p[0] to p[1].split(",").filter { it.isNotBlank() } }) }
    var openedFolder by remember { mutableStateOf<String?>(null) }
    var folderNameDraft by remember { mutableStateOf("") }
    var folderNames by remember { mutableStateOf(prefs.getString("folderNames", "").orEmpty().split(";").filter { it.contains(":") }.associate { val p = it.split(":", limit = 2); p[0] to p[1] }) }
    var draggingPackage by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    val tileBounds = remember { mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var pinned by remember {
        mutableStateOf(prefs.getStringSet("dock", emptySet())?.toSet().orEmpty())
    }
    var dockOrder by remember { mutableStateOf(prefs.getString("dockOrder", "").orEmpty().split("|").filter { it.isNotBlank() }) }
    val discoveredApps = remember(refreshKey) { loadLaunchableApps(context.packageManager) }
    val apps = remember(discoveredApps, appOrder) { val byPackage = discoveredApps.associateBy { it.packageName }; appOrder.mapNotNull { byPackage[it] } + discoveredApps.filter { it.packageName !in appOrder } }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val pages = maxOf(1, (filtered.size + PAGE_SIZE - 1) / PAGE_SIZE)
    val pager = rememberPagerState(pageCount = { pages })
    val scope = rememberCoroutineScope()
    val dockApps = (dockOrder.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg && pinned.contains(pkg) } } + apps.filter { pinned.contains(it.packageName) && it.packageName !in dockOrder }).distinctBy { it.packageName }.take(5)
    val bg = if (dark) Color(0xFF171717) else Color(0xFFF3F1EF)
    val panel = if (dark) Color(0xFF292725) else Color.White
    val primaryText = if (dark) Color(0xFFF5F2EF) else Color(0xFF24211F)
    val secondaryText = if (dark) Color(0xFFAAA39E) else Color(0xFF827B75)

    fun togglePin(app: LaunchableApp) {
        val adding = !pinned.contains(app.packageName)
        pinned = if (adding) (pinned + app.packageName).toList().takeLast(5).toSet() else pinned - app.packageName
        dockOrder = if (adding) (dockOrder.filter { it != app.packageName } + app.packageName).takeLast(5) else dockOrder.filterNot { it == app.packageName }
        prefs.edit().putStringSet("dock", pinned).putString("dockOrder", dockOrder.joinToString("|")).apply()
    }
    fun moveDockItem(packageName: String, delta: Int) {
        val ordered = (dockApps.map { it.packageName }.toMutableList())
        val from = ordered.indexOf(packageName)
        val to = from + delta
        if (from >= 0 && to in ordered.indices) {
            val item = ordered.removeAt(from)
            ordered.add(to, item)
            dockOrder = ordered
            prefs.edit().putString("dockOrder", dockOrder.joinToString("|")).apply()
        }
    }
    fun launch(app: LaunchableApp) { context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) } }
    fun storeCapsule(item: String) {
        capsuleItems = listOf(capsuleCategory + "\u001e" + item) + capsuleItems
        prefs.edit().putString("capsules", capsuleItems.joinToString("\u001F")).apply()
        capsuleDraft = ""
    }
    fun scheduleCapsuleReminder(item: String, triggerAt: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val requestCode = (item + triggerAt).hashCode()
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("reminder_text", item).putExtra("reminder_request_code", requestCode)
        val pending = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val schedules = prefs.getStringSet("reminderSchedules", emptySet()).orEmpty().toMutableSet()
        schedules.add("$triggerAt\\u001f$requestCode\\u001f$item")
        prefs.edit().putStringSet("reminderSchedules", schedules).apply()
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        Toast.makeText(context, "提醒已设置（系统可能会延后非精确定时提醒）", Toast.LENGTH_LONG).show()
    }
    fun saveOrder(value: List<String>) { appOrder = value; prefs.edit().putString("appOrder", value.joinToString("|")).apply() }
    fun saveFolders(value: Map<String, List<String>>) { folderGroups = value; prefs.edit().putString("folders", value.entries.joinToString(";") { it.key + ":" + it.value.joinToString(",") }).apply() }
    fun saveFolderNames(value: Map<String, String>) { folderNames = value; prefs.edit().putString("folderNames", value.entries.joinToString(";") { it.key + ":" + it.value.replace(";", " ").replace(":", " ") }).apply() }
    fun launchSplit(app: LaunchableApp) {
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        try { context.startActivity(intent, ActivityOptions.makeBasic().toBundle()) }
        catch (_: Exception) { Toast.makeText(context, "系统未允许此应用进入分屏，请使用系统分屏手势", Toast.LENGTH_LONG).show() }
    }
    fun finishDrag(source: String) {
        val center = tileBounds[source]?.center?.plus(dragDelta)
        if (center != null) {
            val leftEdge = tileBounds.values.minOfOrNull { it.left } ?: 0f
            val rightEdge = tileBounds.values.maxOfOrNull { it.right } ?: Float.MAX_VALUE
            val draggedOutward = center.x < leftEdge - 48f || center.x > rightEdge + 48f
            if (draggedOutward) {
                apps.firstOrNull { it.packageName == source }?.let { launchSplit(it) }
                draggingPackage = null
                dragDelta = Offset.Zero
                return
            }
            val target = tileBounds.entries.firstOrNull { it.key != source && it.value.contains(center) }?.key
            if (target != null) {
                val sf = folderGroups.entries.firstOrNull { source in it.value }?.key
                val tf = folderGroups.entries.firstOrNull { target in it.value }?.key
                val members = (folderGroups[sf ?: source].orEmpty() + source + folderGroups[tf ?: target].orEmpty() + target).distinct()
                saveFolders(folderGroups - listOfNotNull(sf, tf).toSet() + (members.first() to members))
                Toast.makeText(context, "文件夹已创建", Toast.LENGTH_SHORT).show()
            } else {
            val ordered = appOrder.toMutableList().ifEmpty { apps.map { it.packageName }.toMutableList() }
            val target = tileBounds.entries.filter { it.key != source }.minByOrNull { (it.value.center - center).getDistance() }?.key
            val from = ordered.indexOf(source); val to = target?.let { ordered.indexOf(it) } ?: -1
            if (from >= 0 && to >= 0) { val item = ordered.removeAt(from); ordered.add(to.coerceIn(0, ordered.size), item); saveOrder(ordered) }
            }
        }
        draggingPackage = null; dragDelta = Offset.Zero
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
                        Text(if (showSettings) "偏好设置" else if (activeTool == "bigbang") "大爆炸" else if (activeTool == "capsule") "闪念胶囊" else "桌面", color = primaryText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { activeTool = ""; showSettings = false; refreshKey++ }) { Icon(Icons.Default.Refresh, "刷新应用", tint = primaryText) }
                    IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Default.Settings, "设置", tint = primaryText) }
                }

                if (activeTool == "bigbang") {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("把一段文字拆开，逐条提取重点，方便复制和分享。", color = secondaryText, fontSize = 14.sp)
                        OutlinedTextField(value = bigBangText, onValueChange = { bigBangText = it }, modifier = Modifier.fillMaxWidth().weight(1f), label = { Text("粘贴或输入要处理的文字") }, placeholder = { Text("支持按标点和换行拆分") })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.let { bigBangText = it } }, modifier = Modifier.weight(1f)) { Text("读取剪贴板") }
                            Button(onClick = { bigBangText = "" }, modifier = Modifier.weight(1f)) { Text("清空") }
                        }
                        val pieces = bigBangText.split(Regex("[，。！？；、\\n,.!?;]+")).map { it.trim() }.filter { it.isNotBlank() }
                        Text("拆解结果 · ${pieces.size} 条", color = primaryText, fontWeight = FontWeight.Bold)
                        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pieces) { piece ->
                                Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(piece, color = primaryText, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { clipboard.setPrimaryClip(ClipData.newPlainText("SmartisanX", piece)) }) { Text("复制") }
                                    }
                                }
                            }
                        }
                        Button(onClick = {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, pieces.joinToString("\n"))
                            context.startActivity(Intent.createChooser(send, "分享拆解结果"))
                        }, enabled = pieces.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("分享全部结果") }
                    }
                } else if (activeTool == "capsule") {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("随手记下灵感、待办和提醒事项。内容保存在本机。", color = secondaryText, fontSize = 14.sp)
                        OutlinedTextField(value = capsuleDraft, onValueChange = { capsuleDraft = it }, modifier = Modifier.fillMaxWidth(), label = { Text("此刻想到什么？") }, placeholder = { Text("写下一个念头或待办…") })
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("灵感", "待办", "提醒").forEach { category -> FilterChip(selected = capsuleCategory == category, onClick = { capsuleCategory = category }, label = { Text(category) }) }
                        }
                        Button(onClick = {
                            val item = capsuleDraft.trim()
                            if (item.isNotEmpty()) {
                                if (capsuleCategory == "提醒") {
                                    val now = Calendar.getInstance()
                                    DatePickerDialog(context, { _, year, month, day ->
                                        TimePickerDialog(context, { _, hour, minute ->
                                            val whenToRemind = Calendar.getInstance().apply { set(year, month, day, hour, minute, 0); set(Calendar.MILLISECOND, 0) }
                                            if (whenToRemind.timeInMillis <= System.currentTimeMillis()) Toast.makeText(context, "请选择未来的时间", Toast.LENGTH_SHORT).show()
                                            else { storeCapsule(item); scheduleCapsuleReminder(item, whenToRemind.timeInMillis) }
                                        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
                                    }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).apply { datePicker.minDate = System.currentTimeMillis() }.show()
                                } else storeCapsule(item)
                            }
                        }, enabled = capsuleDraft.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(if (capsuleCategory == "提醒") "设置提醒并收进胶囊" else "收进胶囊") }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("我的胶囊 · ${capsuleItems.size}", color = primaryText, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            listOf("全部", "灵感", "待办", "提醒").forEach { category -> TextButton(onClick = { capsuleFilter = category }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text(category, color = if (capsuleFilter == category) SmartisanRed else secondaryText, fontSize = 11.sp) } }
                        }
                        val visibleCapsules = capsuleItems.withIndex().filter { capsuleFilter == "全部" || it.value.substringBefore("\u001e", "灵感") == capsuleFilter }
                        if (capsuleItems.isEmpty()) {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("还没有记录，先收下一条灵感吧。", color = secondaryText) }
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(visibleCapsules, key = { _, indexed -> indexed.index }) { _, indexed ->
                                    val itemIndex = indexed.index
                                    val stored = indexed.value
                                    val category = stored.substringBefore("\u001e", "灵感")
                                    val body = if (stored.contains("\u001e")) stored.substringAfter("\u001e") else stored
                                    Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(category, color = SmartisanRed, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                                TextButton(onClick = { clipboard.setPrimaryClip(ClipData.newPlainText("SmartisanX", body)) }) { Text("复制") }
                                                TextButton(onClick = {
                                                    capsuleItems = capsuleItems.toMutableList().also { it.removeAt(itemIndex) }
                                                    prefs.edit().putString("capsules", capsuleItems.joinToString("\u001F")).apply()
                                                }) { Text("删除") }
                                            }
                                            Text(body, color = primaryText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (showSettings) {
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
                            if (dockApps.isEmpty()) Text("在桌面长按应用图标，可固定到 Dock", color = secondaryText, fontSize = 13.sp)
                            dockApps.forEachIndexed { index, app ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(app.label, color = primaryText, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { moveDockItem(app.packageName, -1) }, enabled = index > 0) { Text("上移") }
                                    TextButton(onClick = { moveDockItem(app.packageName, 1) }, enabled = index < dockApps.lastIndex) { Text("下移") }
                                }
                            }
                            Text("左右滑动切换桌面分页；长按图标可固定或取消固定。", color = secondaryText, fontSize = 13.sp)
                            Text("将 SmartisanX 设为系统默认主屏幕即可使用。", color = secondaryText, fontSize = 13.sp)
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { activeTool = "bigbang" }, modifier = Modifier.weight(1f)) { Text("✳ 大爆炸") }
                        OutlinedButton(onClick = { activeTool = "capsule" }, modifier = Modifier.weight(1f)) { Text("● 闪念胶囊") }
                    }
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
                            val rawPageApps = filtered.drop(page * PAGE_SIZE).take(PAGE_SIZE)
                            val hiddenFolderMembers = folderGroups.values.flatten().toSet() - folderGroups.keys
                            val pageApps = rawPageApps.filter { it.packageName !in hiddenFolderMembers }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(pageApps, key = { it.packageName + "/" + it.className }) { app ->
                                    val folder = folderGroups[app.packageName]
                                    if (folder != null) FolderTile(count = folder.size, name = folderNames[app.packageName] ?: "文件夹", dark = dark, primaryText = primaryText, onOpen = { folderNameDraft = folderNames[app.packageName] ?: "文件夹"; openedFolder = app.packageName }) else AppTile(
                                        app = app, dark = dark, pinned = pinned.contains(app.packageName), primaryText = primaryText,
                                        onLaunch = { launch(app) }, onTogglePin = { togglePin(app) },
                                        onPosition = { tileBounds[app.packageName] = it },
                                        onDragStart = { draggingPackage = app.packageName; dragDelta = Offset.Zero },
                                        onDrag = { dragDelta += it }, onDragEnd = { finishDrag(app.packageName) },
                                        onSplit = { launchSplit(app) }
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
            openedFolder?.let { folderId ->
                val members = folderGroups[folderId].orEmpty().mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
                AlertDialog(
                    onDismissRequest = { openedFolder = null },
                    title = { OutlinedTextField(value = folderNameDraft, onValueChange = { folderNameDraft = it }, singleLine = true, label = { Text("文件夹名称") }) },
                    text = { Column { members.forEachIndexed { index, member ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { openedFolder = null; launch(member) }, modifier = Modifier.weight(1f)) { Text(member.label) }
                            TextButton(onClick = {
                                val ordered = folderGroups[folderId].orEmpty().toMutableList()
                                if (index > 0) { val item = ordered.removeAt(index); ordered.add(index - 1, item); saveFolders(folderGroups + (folderId to ordered)) }
                            }, enabled = index > 0) { Text("↑") }
                            TextButton(onClick = {
                                val ordered = folderGroups[folderId].orEmpty().toMutableList()
                                if (index < ordered.lastIndex) { val item = ordered.removeAt(index); ordered.add(index + 1, item); saveFolders(folderGroups + (folderId to ordered)) }
                            }, enabled = index < members.lastIndex) { Text("↓") }
                        }
                    } } },
                    confirmButton = { Row { TextButton(onClick = { saveFolderNames(folderNames + (folderId to folderNameDraft.trim().ifBlank { "文件夹" })); openedFolder = null }) { Text("保存名称") }; TextButton(onClick = { saveFolders(folderGroups - folderId); saveFolderNames(folderNames - folderId); openedFolder = null }) { Text("解散") } } },
                    dismissButton = { TextButton(onClick = { openedFolder = null }) { Text("关闭") } }
                )
            }
        }
    }
}

@Composable
private fun FolderTile(count: Int, name: String, dark: Boolean, primaryText: Color, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(15.dp)).background(if (dark) Color(0xFF393633) else Color.White), contentAlignment = Alignment.Center) {
            Text("▦", color = SmartisanRed, fontSize = 30.sp)
            Text(count.toString(), color = primaryText, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(name, color = primaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: LaunchableApp, dark: Boolean, pinned: Boolean, primaryText: Color,
    onLaunch: () -> Unit, onTogglePin: () -> Unit,
    onPosition: (androidx.compose.ui.geometry.Rect) -> Unit,
    onDragStart: () -> Unit, onDrag: (Offset) -> Unit, onDragEnd: () -> Unit, onSplit: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .onGloballyPositioned { onPosition(it.boundsInRoot()) }
            .pointerInput(app.packageName) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() }, onDragEnd = onDragEnd, onDragCancel = onDragEnd,
                    onDrag = { change, amount -> change.consume(); onDrag(amount) }
                )
            }
            .clickable(onClick = onLaunch).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            AppIcon(app, dark)
            if (pinned) Box(Modifier.padding(2.dp).size(8.dp).clip(RoundedCornerShape(50.dp)).background(SmartisanRed))
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(if (pinned) "从 Dock 取消固定" else "固定到 Dock") }, onClick = { onTogglePin(); menu = false })
                DropdownMenuItem(text = { Text("尝试分屏打开") }, onClick = { onSplit(); menu = false })
                DropdownMenuItem(text = { Text("打开应用") }, onClick = { onLaunch(); menu = false })
            }
            Text("⋯", color = primaryText, modifier = Modifier.align(Alignment.BottomEnd).clickable { menu = true }.padding(2.dp))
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
