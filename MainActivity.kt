package com.example.mycustomos

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BackHandler(enabled = true) { }
            LauncherScreen()
        }
    }
}

@Composable
fun LauncherScreen() {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val allApps = remember { getInstalledApps(context) }

    // Load system wallpaper
    val wallpaper = remember { getSystemWallpaper(context) }

    // Real-time clock state updated every second
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val timeString = remember(currentTime) {
        SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(currentTime))
    }
    val dateString = remember(currentTime) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(currentTime))
    }

    val filteredApps = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (wallpaper != null) {
                    Modifier
                } else {
                    Modifier.background(Color(0xFF0D0D0D))
                }
            )
    ) {
        // Fallback or Wallpaper background
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = "System Wallpaper",
                modifier = Modifier.fillMaxSize()
            )
            // Dark overlay so text remains readable over any wallpaper
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            // Live Clock & Date
            Text(
                text = timeString,
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = dateString,
                color = Color(0xFFCCCCCC),
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search apps...", color = Color.LightGray) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color(0x88FFFFFF)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            // App List with Icons
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredApps) { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { launchApp(context, app.packageName) }
                            .padding(vertical = 10.dp)
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(end = 16.dp)
                            )
                        }
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

fun getInstalledApps(context: Context): List<AppInfo> {
    val pm: PackageManager = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val apps = pm.queryIntentActivities(intent, 0)
    return apps.mapNotNull { resolveInfo ->
        val label = resolveInfo.loadLabel(pm).toString()
        val packageName = resolveInfo.activityInfo.packageName
        val drawableIcon: Drawable? = resolveInfo.loadIcon(pm)
        val bitmapIcon = drawableIcon?.toBitmap(width = 96, height = 96)?.asImageBitmap()

        if (packageName != context.packageName) {
            AppInfo(label, packageName, bitmapIcon)
        } else null
    }.sortedBy { it.label.lowercase() }
}

fun getSystemWallpaper(context: Context): ImageBitmap? {
    return try {
        val wallpaperManager = WallpaperManager.getInstance(context)
        val drawable = wallpaperManager.drawable
        drawable?.toBitmap()?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

fun launchApp(context: Context, packageName: String) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (launchIntent != null) {
        context.startActivity(launchIntent)
    }
}
