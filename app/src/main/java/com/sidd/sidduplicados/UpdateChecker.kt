package com.sidd.sidduplicados

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

private const val VERSION_URL = "https://raw.githubusercontent.com/cuentalmt17-spec/Sidduplicados/main/version.json"
private const val CURRENT_VERSION_CODE = 2

@Composable
fun UpdateButton() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var latestCode by remember { mutableIntStateOf(CURRENT_VERSION_CODE) }
    var latestName by remember { mutableStateOf("1.0.1") }
    var latestApkUrl by remember { mutableStateOf("https://github.com/cuentalmt17-spec/Sidduplicados/releases/latest/download/Sidduplicados.apk") }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }

    suspend fun checkUpdate(): Boolean = withContext(Dispatchers.IO) {
        val json = URL(VERSION_URL).openConnection().apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Cache-Control", "no-cache")
        }.getInputStream().bufferedReader().use { it.readText() }
        val data = JSONObject(json)
        latestCode = data.getInt("versionCode")
        latestName = data.getString("versionName")
        latestApkUrl = data.optString("apkUrl", latestApkUrl)
        latestCode > CURRENT_VERSION_CODE
    }

    OutlinedButton(
        enabled = !checking && !downloading,
        onClick = {
            scope.launch {
                checking = true
                try {
                    val available = checkUpdate()
                    if (available) {
                        val request = DownloadManager.Request(Uri.parse(latestApkUrl))
                            .setTitle("Sidduplicados $latestName")
                            .setDescription("Descargando actualización")
                            .setMimeType("application/vnd.android.package-archive")
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalFilesDir(
                                context, Environment.DIRECTORY_DOWNLOADS, "Sidduplicados.apk"
                            )
                        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        manager.enqueue(request)
                        downloading = true
                        Toast.makeText(context, "Descarga iniciada. Abre la notificación al terminar para instalar.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Ya tienes la versión más reciente.", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(context, "No se pudo comprobar la actualización. Inténtalo de nuevo.", Toast.LENGTH_LONG).show()
                } finally {
                    checking = false
                }
            }
        }
    ) {
        Icon(Icons.Default.CloudDownload, contentDescription = null)
        Text(
            when {
                checking -> "Comprobando…"
                downloading -> "Descargando…"
                latestCode > CURRENT_VERSION_CODE -> "Actualizar"
                else -> "Actualizar"
            }
        )
    }

    LaunchedEffect(Unit) {
        runCatching { checkUpdate() }
    }
}
