package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.WebAppEntity
import com.example.ui.components.TurboWebView
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepPurpleContainer
import com.example.ui.theme.DeepPurpleOnPrimary
import com.example.ui.theme.ElegantBackground
import com.example.ui.theme.ElegantCard
import com.example.ui.theme.ElegantCardBorder
import com.example.ui.theme.ElegantSurface
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.MintSpeed
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.TextGrayLight
import com.example.ui.theme.TextGrayMuted
import com.example.ui.theme.TextWhite
import com.example.util.TurboPowerManager
import com.example.util.WebShortcutHelper

@Composable
fun InAppBrowserScreen(
    app: WebAppEntity?,
    instantUrl: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val targetUrl = app?.url ?: instantUrl ?: "https://google.com"
    val appName = app?.name ?: "WebNative App"

    var currentProgress by remember { mutableFloatStateOf(0f) }
    var currentTitle by remember { mutableStateOf(appName) }
    var isDesktopMode by remember { mutableStateOf(app?.isDesktopMode ?: false) }
    var isAdBlockEnabled by remember { mutableStateOf(app?.isAdBlockEnabled ?: true) }
    var isOledBlackMode by remember { mutableStateOf(app?.isOledBlackMode ?: false) }
    var isKeepAwakeActive by remember { mutableStateOf(true) }
    var blockedAdsCount by remember { mutableIntStateOf(0) }
    var isDockExpanded by remember { mutableStateOf(false) }

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // High performance screen keep-on
    DisposableEffect(Unit) {
        if (activity != null) {
            TurboPowerManager.setKeepScreenOn(activity, true)
            TurboPowerManager.acquireWakeLock(context, "WebNative:Player:$appName")
        }
        onDispose {
            if (activity != null) {
                TurboPowerManager.setKeepScreenOn(activity, false)
                TurboPowerManager.releaseWakeLock()
            }
        }
    }

    // Handle back navigation
    BackHandler {
        if (customVideoView != null) {
            customViewCallback?.onCustomViewHidden()
            customVideoView = null
        } else if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        } else {
            onClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen WebView
        TurboWebView(
            url = targetUrl,
            modifier = Modifier.fillMaxSize(),
            isDesktopMode = isDesktopMode,
            isAdBlockEnabled = isAdBlockEnabled,
            isHardwareBoostEnabled = app?.isHardwareBoostEnabled ?: true,
            isOledBlackMode = isOledBlackMode,
            customCss = app?.customCss ?: "",
            customJs = app?.customJs ?: "",
            onProgressChange = { currentProgress = it },
            onTitleChange = { currentTitle = it },
            onBlockedAdCountChange = { blockedAdsCount = it },
            onWebViewCreated = { webViewInstance = it },
            onCustomViewShow = { view, callback ->
                customVideoView = view
                customViewCallback = callback
            },
            onCustomViewHide = {
                customVideoView = null
                customViewCallback = null
            }
        )

        // Loading Progress Indicator
        if (currentProgress < 1f) {
            LinearProgressIndicator(
                progress = { currentProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
                color = LavenderPrimary,
                trackColor = Color.Transparent
            )
        }

        // Custom Fullscreen Video Container Overlay
        if (customVideoView != null) {
            AndroidView(
                factory = { _ ->
                    FrameLayout(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        addView(customVideoView)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }

        // Collapsible Floating Speed Dock in Elegant Dark
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, LavenderPrimary.copy(alpha = 0.4f), RoundedCornerShape(26.dp)),
                color = ElegantSurface.copy(alpha = 0.95f),
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Expanded Dock Actions
                    AnimatedVisibility(
                        visible = isDockExpanded,
                        enter = slideInVertically() + fadeIn(),
                        exit = slideOutVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .padding(bottom = 10.dp)
                        ) {
                            // Title & Domain
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = LavenderPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = currentTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (app != null) {
                                    IconButton(
                                        onClick = {
                                            WebShortcutHelper.pinWebAppShortcut(context, app)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.PushPin, contentDescription = "Fijar a inicio", tint = LavenderPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Action Pills Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                // Desktop toggle
                                SpeedDockActionItem(
                                    icon = Icons.Default.Computer,
                                    label = if (isDesktopMode) "Escritorio" else "Móvil",
                                    isActive = isDesktopMode,
                                    activeColor = LavenderPrimary,
                                    onClick = {
                                        isDesktopMode = !isDesktopMode
                                        webViewInstance?.reload()
                                    }
                                )

                                // AdBlock toggle
                                SpeedDockActionItem(
                                    icon = Icons.Default.Security,
                                    label = "$blockedAdsCount Ads",
                                    isActive = isAdBlockEnabled,
                                    activeColor = MintSpeed,
                                    onClick = {
                                        isAdBlockEnabled = !isAdBlockEnabled
                                        webViewInstance?.reload()
                                    }
                                )

                                // OLED Dark Mode toggle
                                SpeedDockActionItem(
                                    icon = Icons.Default.DarkMode,
                                    label = "OLED",
                                    isActive = isOledBlackMode,
                                    activeColor = AmberEnergy,
                                    onClick = {
                                        isOledBlackMode = !isOledBlackMode
                                        webViewInstance?.reload()
                                    }
                                )

                                // Keep Screen Awake toggle
                                SpeedDockActionItem(
                                    icon = Icons.Default.Bolt,
                                    label = "Turbo",
                                    isActive = isKeepAwakeActive,
                                    activeColor = RoseAccent,
                                    onClick = {
                                        isKeepAwakeActive = !isKeepAwakeActive
                                        if (activity != null) {
                                            TurboPowerManager.setKeepScreenOn(activity, isKeepAwakeActive)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Main Capsule Row (Always visible or compact)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Back
                        IconButton(
                            onClick = { webViewInstance?.goBack() },
                            enabled = webViewInstance?.canGoBack() == true,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Atrás",
                                tint = if (webViewInstance?.canGoBack() == true) TextWhite else TextGrayLight.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Forward
                        IconButton(
                            onClick = { webViewInstance?.goForward() },
                            enabled = webViewInstance?.canGoForward() == true,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Adelante",
                                tint = if (webViewInstance?.canGoForward() == true) TextWhite else TextGrayLight.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Reload
                        IconButton(
                            onClick = { webViewInstance?.reload() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Recargar",
                                tint = LavenderPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Expand / Collapse Speed Controls
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(LavenderPrimary.copy(alpha = 0.15f))
                                .clickable { isDockExpanded = !isDockExpanded }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isDockExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = "Expandir",
                                    tint = LavenderPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Turbo Dock",
                                    color = LavenderPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Close / Exit
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_browser_player_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Salir",
                                tint = CoralError,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedDockActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) activeColor.copy(alpha = 0.2f) else ElegantCard)
            .border(1.dp, if (isActive) activeColor else ElegantCardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (isActive) activeColor else TextGrayLight,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (isActive) activeColor else TextGrayLight,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}
