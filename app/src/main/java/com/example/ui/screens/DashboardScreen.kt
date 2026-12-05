package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.theme.LocalExtendedColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onToggleAutoReply: (Boolean) -> Unit,
    onSaveDefaultReply: (String) -> Unit,
    onSaveAccountLabel: (String) -> Unit,
    onToggleMessenger: (Boolean) -> Unit,
    onToggleMessengerLite: (Boolean) -> Unit,
    onToggleFacebookApp: (Boolean) -> Unit,
    onToggleIgnoreGroups: (Boolean) -> Unit,
    onSelectCooldown: (Int) -> Unit,
    onOpenInAppFacebook: () -> Unit,
    onOpenInstalledFacebookApp: () -> Unit,
    onNavigateToSetup: () -> Unit,
    onSendTestSimulation: (String, String) -> Unit,
    onPermissionUpdated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val sys = uiState.systemState

    val isPageModeReady = settings.pageApiEnabled && settings.hasPageCredentials
    val isAnyChannelReady = isPageModeReady || sys.isNotificationAccessGranted

    var draftDefaultReply by remember { mutableStateOf(settings.defaultReplyMessage) }
    LaunchedEffect(settings.defaultReplyMessage) {
        draftDefaultReply = settings.defaultReplyMessage
    }

    var draftAccountLabel by remember { mutableStateOf(settings.facebookAccountLabel) }
    LaunchedEffect(settings.facebookAccountLabel) {
        draftAccountLabel = settings.facebookAccountLabel
    }

    var testSender by remember { mutableStateOf("Rahim Ahmed") }
    var testMessage by remember { mutableStateOf("Bhai, kemon achen?") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionUpdated()
        if (granted) {
            onSendTestSimulation(testSender, testMessage)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Engine Card
        item {
            HeroStatusCard(
                isAutoReplyEnabled = settings.isAutoReplyEnabled,
                isAnyChannelReady = isAnyChannelReady,
                isPageModeReady = isPageModeReady,
                pageName = settings.pageName,
                todaySentCount = uiState.todaySentCount,
                totalSentCount = uiState.totalSentCount,
                onToggleAutoReply = onToggleAutoReply,
                onNavigateToSetup = onNavigateToSetup
            )
        }

        // 2. In-App Facebook & Page Status Card
        item {
            FacebookAccountCard(
                isInAppFbLoggedIn = sys.isInAppFbLoggedIn,
                isPageModeReady = isPageModeReady,
                pageName = settings.pageName,
                messengerInstalled = sys.installedApps.messengerInstalled,
                messengerLiteInstalled = sys.installedApps.messengerLiteInstalled,
                facebookInstalled = sys.installedApps.facebookInstalled,
                accountLabel = draftAccountLabel,
                onAccountLabelChange = { draftAccountLabel = it },
                onSaveAccountLabel = { onSaveAccountLabel(draftAccountLabel) },
                onOpenInAppFacebook = onOpenInAppFacebook,
                onOpenFacebookApp = onOpenInstalledFacebookApp
            )
        }

        // 3. Default Auto-Reply Editor Card
        item {
            val presets = listOf(
                "Busy" to stringResource(R.string.preset_busy),
                "Banglish" to stringResource(R.string.preset_banglish),
                "Shop" to stringResource(R.string.preset_shop),
                "Away" to stringResource(R.string.preset_away)
            )
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MarkChatRead,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.default_reply_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.default_reply_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftDefaultReply,
                        onValueChange = { draftDefaultReply = it },
                        placeholder = { Text(stringResource(R.string.default_reply_placeholder)) },
                        minLines = 3,
                        maxLines = 5,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("default_reply_input")
                    )

                    Text(
                        text = stringResource(R.string.quick_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { (label, presetText) ->
                            AssistChip(
                                onClick = {
                                    draftDefaultReply = presetText
                                    onSaveDefaultReply(presetText)
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("preset_chip_${label.lowercase()}")
                            )
                        }
                    }

                    Button(
                        onClick = { onSaveDefaultReply(draftDefaultReply) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_default_reply_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.save_reply_button))
                    }
                }
            }
        }

        // 4. Smart Controls & Monitored Apps Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.smart_controls_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.cooldown_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val cooldownOptions = listOf(
                        0 to "Every msg",
                        1 to "1 min",
                        5 to "5 min",
                        15 to "15 min",
                        60 to "1 hr"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cooldownOptions.forEach { (minutes, label) ->
                            FilterChip(
                                selected = settings.cooldownMinutes == minutes,
                                onClick = { onSelectCooldown(minutes) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("cooldown_$minutes")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Text(
                        text = stringResource(R.string.target_apps_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = settings.monitorMessenger,
                            onClick = { onToggleMessenger(!settings.monitorMessenger) },
                            label = { Text(stringResource(R.string.app_messenger)) },
                            leadingIcon = if (settings.monitorMessenger) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("filter_messenger")
                        )
                        FilterChip(
                            selected = settings.monitorMessengerLite,
                            onClick = { onToggleMessengerLite(!settings.monitorMessengerLite) },
                            label = { Text(stringResource(R.string.app_messenger_lite)) },
                            leadingIcon = if (settings.monitorMessengerLite) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("filter_messenger_lite")
                        )
                        FilterChip(
                            selected = settings.monitorFacebookApp,
                            onClick = { onToggleFacebookApp(!settings.monitorFacebookApp) },
                            label = { Text(stringResource(R.string.app_facebook)) },
                            leadingIcon = if (settings.monitorFacebookApp) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("filter_facebook")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ignore_groups_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.ignore_groups_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.ignoreGroupChats,
                            onCheckedChange = onToggleIgnoreGroups,
                            modifier = Modifier.testTag("ignore_groups_switch")
                        )
                    }
                }
            }
        }

        // 5. Live Notification Test Simulator Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.test_card_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.test_card_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = testSender,
                        onValueChange = { testSender = it },
                        placeholder = { Text(stringResource(R.string.test_sender_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_sender_input")
                    )

                    OutlinedTextField(
                        value = testMessage,
                        onValueChange = { testMessage = it },
                        placeholder = { Text(stringResource(R.string.test_message_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_message_input")
                    )

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !sys.hasPostNotificationPermission
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestSimulation(testSender, testMessage)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("simulate_message_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.send_test_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    isAutoReplyEnabled: Boolean,
    isAnyChannelReady: Boolean,
    isPageModeReady: Boolean,
    pageName: String,
    todaySentCount: Int,
    totalSentCount: Int,
    onToggleAutoReply: (Boolean) -> Unit,
    onNavigateToSetup: () -> Unit
) {
    val extended = LocalExtendedColors.current
    val isLive = isAutoReplyEnabled && isAnyChannelReady

    val startColor by animateColorAsState(
        targetValue = if (isLive) extended.heroActiveStart else extended.heroIdleStart,
        animationSpec = tween(300),
        label = "heroStart"
    )
    val endColor by animateColorAsState(
        targetValue = if (isLive) extended.heroActiveEnd else extended.heroIdleEnd,
        animationSpec = tween(300),
        label = "heroEnd"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(if (isLive) pulseAlpha else 1f)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isLive -> Color.White
                                    !isAnyChannelReady -> extended.warning
                                    else -> Color.White.copy(alpha = 0.5f)
                                }
                            )
                    )
                    Text(
                        text = when {
                            !isAnyChannelReady -> stringResource(R.string.status_needs_access)
                            isAutoReplyEnabled -> stringResource(R.string.status_active)
                            else -> stringResource(R.string.status_paused)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }

                Switch(
                    checked = isAutoReplyEnabled,
                    onCheckedChange = onToggleAutoReply,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.secondary,
                        checkedTrackColor = Color.White,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.testTag("master_auto_reply_switch")
                )
            }

            Text(
                text = when {
                    !isAnyChannelReady -> stringResource(R.string.status_desc_needs_access)
                    isAutoReplyEnabled && isPageModeReady ->
                        "Standalone Page API active for ${pageName.ifBlank { "Facebook Page" }} (no external app required)."
                    isAutoReplyEnabled -> stringResource(R.string.status_desc_active)
                    else -> stringResource(R.string.status_desc_paused)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatPill(
                    label = "TODAY",
                    value = todaySentCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = "TOTAL SENT",
                    value = totalSentCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!isAnyChannelReady) {
                Button(
                    onClick = onNavigateToSetup,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = extended.heroIdleStart
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("hero_open_setup_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Configure Standalone or Notification Mode")
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPageModeReady) {
                            "Standalone Page API • No external apps needed"
                        } else {
                            "Notification listener ready"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = onNavigateToSetup,
                        label = { Text("Setup", color = Color.White) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FacebookAccountCard(
    isInAppFbLoggedIn: Boolean,
    isPageModeReady: Boolean,
    pageName: String,
    messengerInstalled: Boolean,
    messengerLiteInstalled: Boolean,
    facebookInstalled: Boolean,
    accountLabel: String,
    onAccountLabelChange: (String) -> Unit,
    onSaveAccountLabel: () -> Unit,
    onOpenInAppFacebook: () -> Unit,
    onOpenFacebookApp: () -> Unit
) {
    val anyInstalled = messengerInstalled || messengerLiteInstalled || facebookInstalled

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.fb_account_section_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = when {
                                isPageModeReady -> "Page Connected: ${pageName.ifBlank { "Active" }}"
                                isInAppFbLoggedIn -> "In-App Facebook ID: Active"
                                else -> "Keep Facebook ID inside this app"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPageModeReady || isInAppFbLoggedIn) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Button(
                    onClick = onOpenInAppFacebook,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_in_app_fb_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.open_in_app_fb_button))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppInstallChip("In-App FB ID", isInAppFbLoggedIn, activeLabel = "Logged In", idleLabel = "Sign In")
                AppInstallChip("Page API", isPageModeReady, activeLabel = "Connected", idleLabel = "Not linked")
                if (anyInstalled) {
                    AppInstallChip(
                        "External Messenger",
                        messengerInstalled || messengerLiteInstalled,
                        activeLabel = "Installed",
                        idleLabel = "None"
                    )
                }
            }

            Text(
                text = stringResource(R.string.fb_login_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = accountLabel,
                    onValueChange = onAccountLabelChange,
                    label = { Text(stringResource(R.string.fb_account_note_label)) },
                    placeholder = { Text(stringResource(R.string.fb_account_note_placeholder)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("account_label_input")
                )
                Button(
                    onClick = onSaveAccountLabel,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_account_label_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.save_reply_button),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (anyInstalled) {
                OutlinedButton(
                    onClick = onOpenFacebookApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_messenger_button")
                ) {
                    Text("Open External Messenger / Facebook App")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppInstallChip(
    name: String,
    active: Boolean,
    activeLabel: String,
    idleLabel: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (active) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "$name • ${if (active) activeLabel else idleLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = if (active) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
