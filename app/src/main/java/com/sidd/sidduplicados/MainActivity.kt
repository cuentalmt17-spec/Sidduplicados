package com.sidd.sidduplicados

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Paleta exacta de tu icono Sidduplicados
val BgVoid = Color(0xFF050806)
val BgCard = Color(0xFF0C1410)
val BgCardBorder = Color(0xFF193826)
val NeonGreen = Color(0xFF00FF6A)
val NeonGreenSoft = Color(0xFF17D96A)
val TextPrimary = Color(0xFFF0F7F3)
val TextMuted = Color(0xFF7D9A89)
val DangerRed = Color(0xFFFF4D6D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = NeonGreen,
                    background = BgVoid,
                    surface = BgCard,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                SidduplicadosApp()
            }
        }
    }
}

@Composable
fun SidduplicadosApp() {
    var showSplash by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize().background(BgVoid)) {
        if (showSplash) {
            AnimatedIntroSplash(onFinish = { showSplash = false })
        } else {
            MainDashboard()
        }
    }
}

@Composable
fun AnimatedIntroSplash(onFinish: () -> Unit) {
    var startAnim by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(700),
        label = "alpha"
    )
    val infinite = rememberInfiniteTransition(label = "pulse")
    val ringScale by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ring"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ringAlpha"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        delay(2200)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2E1A), BgVoid),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(ringScale)
                        .alpha(ringAlpha)
                        .border(2.dp, NeonGreen, CircleShape)
                )
                Image(
                    painter = painterResource(id = R.drawable.icon),
                    contentDescription = "Sidduplicados",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(140.dp)
                        .scale(scale)
                        .alpha(alpha)
                        .clip(RoundedCornerShape(32.dp))
                        .border(1.5.dp, NeonGreen.copy(alpha = 0.8f), RoundedCornerShape(32.dp))
                )
            }
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = "SIDDUPLICADOS",
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                modifier = Modifier.alpha(alpha)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MOTOR DE PRECISIÓN 95% – 100%",
                color = NeonGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(alpha)
            )
        }
    }
}

@Composable
fun MainDashboard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Escáner, 1 = Manual, 2 = Carpetas
    var minSimilarity by remember { mutableFloatStateOf(95f) }
    var isScanning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Listo para escanear almacenamiento") }
    var groups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }

    val totalReclaimable = groups.sumOf { g -> g.items.filter { it.selected }.sumOf { it.sizeBytes } }
    val selectedCount = groups.sumOf { g -> g.items.count { it.selected } }

    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else true
    }

    fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
            intent.data = Uri.parse("package:${context.packageName}")
            context.startActivity(intent)
        }
    }

    fun startScan() {
        if (!hasStoragePermission()) {
            requestStoragePermission()
            Toast.makeText(context, "Activa el acceso a todos los archivos", Toast.LENGTH_LONG).show()
            return
        }
        scope.launch {
            isScanning = true
            val root = Environment.getExternalStorageDirectory()
            groups = DuplicateEngine.scanDirectory(root, minSimilarity.toInt()) { msg, _ ->
                statusText = msg
            }
            isScanning = false
            selectedTab = if (groups.isNotEmpty()) 1 else 0
        }
    }

    fun deleteSelected() {
        var deleted = 0
        val updatedGroups = groups.mapNotNull { g ->
            val remaining = g.items.filter { item ->
                if (item.selected) {
                    val ok = runCatching { item.file.delete() }.getOrDefault(false)
                    if (ok) deleted++
                    !ok
                } else true
            }
            if (remaining.size > 1) g.copy(items = remaining) else null
        }
        groups = updatedGroups
        Toast.makeText(context, "Se eliminaron $deleted archivos duplicados", Toast.LENGTH_SHORT).show()
    }

    fun deleteByFolder(folderPath: String) {
        var deleted = 0
        val updatedGroups = groups.mapNotNull { g ->
            val remaining = g.items.filter { item ->
                if (item.folderPath == folderPath) {
                    val ok = runCatching { item.file.delete() }.getOrDefault(false)
                    if (ok) deleted++
                    !ok
                } else true
            }
            if (remaining.size > 1) g.copy(items = remaining) else null
        }
        groups = updatedGroups
        Toast.makeText(context, "Eliminados $deleted duplicados de la carpeta", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        containerColor = BgVoid,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icon),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, NeonGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sidduplicados", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${groups.size} grupos detectados",
                        color = NeonGreenSoft,
                        fontSize = 12.sp
                    )
                }
                UpdateButton()
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF070D09), tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Radar, null) },
                    label = { Text("Escáner") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BgVoid,
                        selectedTextColor = NeonGreen,
                        indicatorColor = NeonGreen,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Checklist, null) },
                    label = { Text("Manual") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BgVoid,
                        selectedTextColor = NeonGreen,
                        indicatorColor = NeonGreen,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.FolderDelete, null) },
                    label = { Text("Carpetas") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BgVoid,
                        selectedTextColor = NeonGreen,
                        indicatorColor = NeonGreen,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(targetState = selectedTab, label = "tab") { tab ->
                when (tab) {
                    0 -> ScannerTab(
                        minSimilarity = minSimilarity,
                        onSimilarityChange = { minSimilarity = it },
                        isScanning = isScanning,
                        statusText = statusText,
                        onScanClick = { startScan() }
                    )
                    1 -> ManualTab(
                        groups = groups,
                        selectedCount = selectedCount,
                        totalReclaimable = totalReclaimable,
                        onToggle = { gId, path ->
                            groups = groups.map { g ->
                                if (g.id == gId) {
                                    g.copy(items = g.items.map {
                                        if (it.file.absolutePath == path) it.copy(selected = !it.selected) else it
                                    })
                                } else g
                            }
                        },
                        onDeleteSelected = { deleteSelected() }
                    )
                    2 -> FolderTab(
                        groups = groups,
                        onDeleteFolder = { path -> deleteByFolder(path) }
                    )
                }
            }
        }
    }
}

@Composable
fun ScannerTab(
    minSimilarity: Float,
    onSimilarityChange: (Float) -> Unit,
    isScanning: Boolean,
    statusText: String,
    onScanClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val infinite = rememberInfiniteTransition(label = "scan")
        val pulse by infinite.animateFloat(
            initialValue = 1f,
            targetValue = if (isScanning) 1.12f else 1.03f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "p"
        )

        Box(
            modifier = Modifier
                .size(190.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(NeonGreen.copy(alpha = 0.22f), Color.Transparent))
                )
                .border(2.dp, NeonGreen.copy(alpha = if (isScanning) 0.9f else 0.45f), CircleShape)
                .clickable(enabled = !isScanning) { onScanClick() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isScanning) {
                    CircularProgressIndicator(color = NeonGreen, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ESCANEANDO", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    Icon(Icons.Default.Search, null, tint = NeonGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("ESCANEAR", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(statusText, color = TextMuted, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(BgCard)
                .border(1.dp, BgCardBorder, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Precisión mínima", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("${minSimilarity.toInt()}%", color = NeonGreen, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            Slider(
                value = minSimilarity,
                onValueChange = onSimilarityChange,
                valueRange = 95f..100f,
                steps = 4,
                colors = SliderDefaults.colors(
                    thumbColor = NeonGreen,
                    activeTrackColor = NeonGreen,
                    inactiveTrackColor = BgCardBorder
                )
            )
            Text(
                text = if (minSimilarity.toInt() == 100)
                    "Solo duplicados 100% idénticos (SHA-256 bit a bit)."
                else
                    "Detecta idénticos (100%) + visuales por calidad/peso (${minSimilarity.toInt()}%–99%).",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun ManualTab(
    groups: List<DuplicateGroup>,
    selectedCount: Int,
    totalReclaimable: Long,
    onToggle: (String, String) -> Unit,
    onDeleteSelected: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (groups.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aún no hay duplicados. Ve a Escáner.", color = TextMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(groups, key = { it.id }) { group ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(BgCard)
                            .border(1.dp, BgCardBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(group.matchType, color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("${group.similarityPercent}%", color = NeonGreen, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        group.items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (item.selected) Color(0xFF1A0F14) else Color(0xFF080E0A))
                                    .clickable { onToggle(group.id, item.file.absolutePath) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { onToggle(group.id, item.file.absolutePath) },
                                    colors = CheckboxDefaults.colors(checkedColor = DangerRed, uncheckedColor = TextMuted)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${item.folderName} • ${item.sizeFormatted} • ${item.qualityLabel} • ${item.durationFormatted}",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            if (selectedCount > 0) {
                Button(
                    onClick = onDeleteSelected,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Icon(Icons.Default.Delete, null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Eliminar $selectedCount (${"%.2f".format(totalReclaimable / 1_048_576.0)} MB)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FolderTab(
    groups: List<DuplicateGroup>,
    onDeleteFolder: (String) -> Unit
) {
    val folderMap = remember(groups) {
        groups.flatMap { it.items }
            .groupBy { it.folderPath }
            .map { (path, list) ->
                FolderSummary(
                    folderPath = path,
                    folderName = list.first().folderName,
                    duplicateCount = list.size,
                    reclaimableBytes = list.sumOf { it.sizeBytes }
                )
            }
            .sortedByDescending { it.reclaimableBytes }
    }

    if (folderMap.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay carpetas con duplicados.", color = TextMuted)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(folderMap, key = { it.folderPath }) { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgCard)
                        .border(1.dp, BgCardBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Folder, null, tint = NeonGreen, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.folderName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "${folder.duplicateCount} archivos • ${"%.2f".format(folder.reclaimableBytes / 1_048_576.0)} MB",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { onDeleteFolder(folder.folderPath) }) {
                        Icon(Icons.Default.DeleteForever, null, tint = DangerRed)
                    }
                }
            }
        }
    }
}
