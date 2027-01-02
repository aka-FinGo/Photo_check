package com.fingo.photocheck.ui.parent

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.fingo.photocheck.R
import com.fingo.photocheck.model.MediaItem
import com.fingo.photocheck.model.MediaType
import com.fingo.photocheck.ui.theme.PhotoCheckThemeTokens
import com.fingo.photocheck.update.UpdateDialog
import com.fingo.photocheck.update.UpdateInfo
import com.fingo.photocheck.update.UpdateManager
import kotlinx.coroutines.launch

private data class ParentAlbumEntry(
    val name: String,
    val count: Int,
    val previewItem: MediaItem
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsScreen(
    mediaList: List<MediaItem>,
    isKidsMode: Boolean,
    whitelistedAlbums: Set<String>,
    timerLimitMinutes: Int,
    isScreenPinned: Boolean = false,
    onToggleScreenPinning: (Boolean) -> Unit = {},
    onRequestBiometricAuth: (title: String, onSuccess: () -> Unit) -> Unit = { _, success -> success() },
    onToggleKidsMode: (Boolean) -> Unit,
    onToggleAlbum: (String) -> Unit,
    onSelectAllAlbums: () -> Unit,
    onClearAllAlbums: () -> Unit,
    onSetTimerLimit: (Int) -> Unit,
    onResetTimer: () -> Unit,
    isTwoMinWarningEnabled: Boolean = true,
    onToggleTwoMinWarning: (Boolean) -> Unit = {},
    isQuickExtendEnabled: Boolean = true,
    onToggleQuickExtend: (Boolean) -> Unit = {},
    onOpenClassicMode: () -> Unit,
    showSlideboxOption: Boolean = false,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors

    var updateInfoState by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateModal by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var customTimerInput by remember { mutableStateOf("") }
    var customTimerError by remember { mutableStateOf<String?>(null) }

    // Pressing Android Back closes the Drawer first, or returns to Kids Gallery
    BackHandler {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            onClose()
        }
    }

    val currentAppVersion = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0.03"
        } catch (e: Exception) {
            "1.0.03"
        }
    }

    val realAlbums = remember(mediaList) {
        mediaList
            .groupBy { it.bucketName.ifBlank { "Galereya" } }
            .map { (name, items) ->
                ParentAlbumEntry(
                    name = name,
                    count = items.size,
                    previewItem = items.first()
                )
            }
            .sortedByDescending { it.count }
    }

    val whitelistedMediaCount = remember(mediaList, whitelistedAlbums) {
        if (whitelistedAlbums.isEmpty()) mediaList.size
        else mediaList.count { it.bucketName in whitelistedAlbums }
    }

    val selectedAlbumsCount = remember(realAlbums, whitelistedAlbums) {
        if (whitelistedAlbums.isEmpty()) realAlbums.size
        else realAlbums.count { it.name in whitelistedAlbums }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colorScheme.surface,
                drawerContentColor = colorScheme.onSurface,
                modifier = Modifier.width(304.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colorScheme.primary.copy(alpha = 0.16f),
                                    colorScheme.surface
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(24.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.parent_center_title),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "v$currentAppVersion",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = tokens.border)

                LazyColumn(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colorScheme.primary
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.parent_drawer_settings),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = true,
                            onClick = { coroutineScope.launch { drawerState.close() } },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = colorScheme.surfaceVariant,
                                selectedTextColor = colorScheme.onBackground
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = tokens.warning
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.parent_drawer_guide),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = false,
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                showGuideDialog = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = tokens.success
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.parent_drawer_update),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = false,
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                Toast.makeText(context, "Yangilanishlar tekshirilmoqda...", Toast.LENGTH_SHORT).show()
                                coroutineScope.launch {
                                    val result = UpdateManager.checkForUpdates(context)
                                    result.onSuccess { info ->
                                        updateInfoState = info
                                        showUpdateModal = true
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            "Xatolik: ${err.localizedMessage ?: "GitHub-ga ulanib bo'lmadi"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = tokens.accentViolet
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.parent_drawer_about),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = false,
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                showAboutDialog = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = colorScheme.error
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.parent_drawer_donate),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = false,
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                val browserIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://aka-fingo.github.io/Photo_check/#donate")
                                )
                                context.startActivity(browserIntent)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.parent_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onBackground
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Menyu",
                                tint = colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colorScheme.onBackground,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(38.dp)
                                .clickable(onClick = onClose)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.parent_done),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.background
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.background
                    )
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: 3-column Bento KPI Summary
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ParentKpiCard(
                            label = stringResource(R.string.parent_kpi_albums),
                            value = selectedAlbumsCount.toString(),
                            accentColor = colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        ParentKpiCard(
                            label = stringResource(R.string.parent_kpi_files),
                            value = whitelistedMediaCount.toString(),
                            accentColor = tokens.success,
                            modifier = Modifier.weight(1f)
                        )
                        ParentKpiCard(
                            label = stringResource(R.string.parent_kpi_timer),
                            value = if (timerLimitMinutes > 0) "${timerLimitMinutes}m" else "∞",
                            accentColor = tokens.warning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Section 2: Screen Time Timer Configuration
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = tokens.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.parent_timer_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface
                                    )
                                }
                                TextButton(onClick = onResetTimer) {
                                    Text(
                                        text = stringResource(R.string.parent_timer_reset),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val timerRow1 = listOf(5, 10, 15, 20)
                            val timerRow2 = listOf(25, 30, 0)
                            val isCustom = timerLimitMinutes !in listOf(5, 10, 15, 20, 25, 30, 0)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                timerRow1.forEach { minutes ->
                                    TimerOptionChip(
                                        label = "${minutes}m",
                                        isSelected = timerLimitMinutes == minutes,
                                        onClick = { onSetTimerLimit(minutes) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                timerRow2.forEach { minutes ->
                                    TimerOptionChip(
                                        label = if (minutes > 0) "${minutes}m" else stringResource(R.string.kids_timer_unlimited),
                                        isSelected = timerLimitMinutes == minutes,
                                        onClick = { onSetTimerLimit(minutes) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (isCustom) {
                                    TimerOptionChip(
                                        label = "${timerLimitMinutes}m",
                                        isSelected = true,
                                        onClick = {
                                            customTimerInput = timerLimitMinutes.toString()
                                            customTimerError = null
                                            showCustomTimerDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = {
                                    customTimerInput = if (timerLimitMinutes > 0) timerLimitMinutes.toString() else ""
                                    customTimerError = null
                                    showCustomTimerDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.borderStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.parent_timer_manual),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onSurface
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = tokens.border)
                            Spacer(modifier = Modifier.height(12.dp))

                            ParentTimerOptionToggle(
                                title = stringResource(R.string.parent_warn_two_min_title),
                                subtitle = stringResource(R.string.parent_warn_two_min_subtitle),
                                checked = isTwoMinWarningEnabled,
                                onCheckedChange = onToggleTwoMinWarning
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            ParentTimerOptionToggle(
                                title = stringResource(R.string.parent_quick_extend_title),
                                subtitle = stringResource(R.string.parent_quick_extend_subtitle),
                                checked = isQuickExtendEnabled,
                                onCheckedChange = onToggleQuickExtend
                            )
                        }
                    }
                }

                // Section 3: Screen Pinning (Kiosk Mode)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isScreenPinned) tokens.success.copy(alpha = 0.5f) else tokens.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isScreenPinned) tokens.successSoft else colorScheme.surfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isScreenPinned) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = null,
                                                tint = if (isScreenPinned) tokens.success else colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.parent_pin_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.parent_pin_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isScreenPinned) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.successSoft
                                    ) {
                                        Text(
                                            text = stringResource(R.string.kids_pinned_label),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.success,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (isScreenPinned) {
                                        onRequestBiometricAuth("Qadashni bekor qilish") {
                                            onToggleScreenPinning(false)
                                        }
                                    } else {
                                        onToggleScreenPinning(true)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isScreenPinned) colorScheme.error else colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isScreenPinned) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isScreenPinned) {
                                        stringResource(R.string.parent_pin_disable)
                                    } else {
                                        stringResource(R.string.parent_pin_enable)
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Section 4: Kids mode toggle & Slidebox card (only visible when Slidebox flag is enabled)
                if (showSlideboxOption) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surface,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChildCare,
                                        contentDescription = null,
                                        tint = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.parent_kids_mode_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.parent_kids_mode_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = isKidsMode,
                                    onCheckedChange = onToggleKidsMode,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = tokens.success
                                    )
                                )
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surface,
                            border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = null,
                                        tint = colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Slidebox Sorter",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Rasmlarni surib savatga tashlash va albomlarga saralash rejimi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onOpenClassicMode,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.secondary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Slidebox rejimiga o'tish", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Section 5: Whitelisted Albums with Preview Thumbnails & Bulk Actions
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.parent_albums_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.parent_albums_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable(onClick = onSelectAllAlbums)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.parent_select_all),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = tokens.dangerSoft,
                                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable(onClick = onClearAllAlbums)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RemoveDone,
                                            contentDescription = null,
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.parent_clear_all),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (realAlbums.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    realAlbums.forEach { album ->
                                        val isChecked = whitelistedAlbums.contains(album.name)
                                        ParentAlbumRow(
                                            album = album,
                                            isChecked = isChecked,
                                            onToggle = { onToggleAlbum(album.name) }
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.parent_albums_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showUpdateModal && updateInfoState != null) {
        UpdateDialog(
            updateInfo = updateInfoState!!,
            onDismiss = { showUpdateModal = false }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            containerColor = colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.parent_drawer_guide),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GuideStepItem(
                        title = "1. Bolalar rejimi",
                        body = "Bola faqat siz ruxsat bergan albomlarni ko'radi. O'chirish va ulashish yopiq. Chiqishda barmoq izi so'raladi."
                    )
                    GuideStepItem(
                        title = "2. Kattalashtirish va surish",
                        body = "Rasmlarni ikki barmoq bilan kattalashtirish yoki ikki marta bosish mumkin. Chapga va o'ngga surib keyingi rasmga o'tiladi."
                    )
                    if (showSlideboxOption) {
                        GuideStepItem(
                            title = "3. Slidebox Sorter",
                            body = "Rasmni tepaga suring — savatga tashlanadi. Pastdagi albom tugmasini bosing — rasm darhol o'sha albomga saralanadi."
                        )
                    }
                    GuideStepItem(
                        title = if (showSlideboxOption) "4. Ekran taymeri" else "3. Ekran taymeri",
                        body = "Vaqt tugaganda dam olish qulf ekrani chiqadi va faqat ota-ona barmoq izi yoki PIN kodi bilan ochiladi."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showGuideDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.parent_drawer_about),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Versiya: v$currentAppVersion",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.primary
                    )
                    Text(
                        text = "Dasturchi: aka-FinGo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Jetpack Compose, Kotlin, Material 3, Biometric, MediaStore",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showCustomTimerDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTimerDialog = false },
            containerColor = colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = tokens.warning
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.parent_timer_manual),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Daqiqalarda kiriting (0 — cheksiz, masalan: 45, 60, 90):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = customTimerInput,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 4) {
                                customTimerInput = input
                                customTimerError = null
                            }
                        },
                        isError = customTimerError != null,
                        supportingText = customTimerError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        placeholder = { Text("45") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colorScheme.onSurface,
                            unfocusedTextColor = colorScheme.onSurface,
                            focusedBorderColor = colorScheme.primary,
                            unfocusedBorderColor = tokens.borderStrong
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = customTimerInput.toIntOrNull()
                        if (parsed == null || parsed < 0 || parsed > 1440) {
                            customTimerError = "0 dan 1440 gacha butun son kiriting"
                        } else {
                            onSetTimerLimit(parsed)
                            showCustomTimerDialog = false
                            Toast.makeText(
                                context,
                                if (parsed > 0) "$parsed daqiqa o'rnatildi" else "Cheksiz vaqt o'rnatildi",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimerDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

@Composable
private fun ParentKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TimerOptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) colorScheme.onBackground else colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) colorScheme.background else colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun ParentAlbumRow(
    album: ParentAlbumEntry,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors

    val previewRequest = remember(album.previewItem.uri, album.previewItem.mediaType) {
        ImageRequest.Builder(context)
            .data(album.previewItem.uri)
            .apply {
                if (album.previewItem.mediaType == MediaType.VIDEO) {
                    videoFrameMillis(1000L)
                    decoderFactory(VideoFrameDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isChecked) colorScheme.surfaceVariant else colorScheme.background,
        border = BorderStroke(
            1.dp,
            if (isChecked) colorScheme.primary.copy(alpha = 0.4f) else tokens.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AsyncImage(
                    model = previewRequest,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.kids_files_count_format, album.count),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isChecked) colorScheme.primary else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (isChecked) colorScheme.primary else colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentTimerOptionToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val tokens = PhotoCheckThemeTokens.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.success
            )
        )
    }
}

@Composable
private fun GuideStepItem(
    title: String,
    body: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}
