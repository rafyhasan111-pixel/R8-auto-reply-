package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AutoReplySettings
import com.example.data.SupportedPackages
import com.example.service.NotificationHelper
import com.example.ui.SystemPermissionState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    settings: AutoReplySettings,
    systemState: SystemPermissionState,
    isVerifyingPage: Boolean,
    onConnectPage: (pageId: String, token: String) -> Unit,
    onTogglePageApiMode: (Boolean) -> Unit,
    onDisconnectPage: () -> Unit,
    onOpenInAppFacebook: () -> Unit,
    onPermissionUpdated: () -> Unit,
    onOpenSpecificApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var draftPageId by remember { mutableStateOf(settings.pageId) }
    var draftToken by remember { mutableStateOf(settings.pageAccessToken) }
    LaunchedEffect(settings.pageId, settings.pageAccessToken) {
        if (draftPageId.isEmpty()) draftPageId = settings.pageId
        if (draftToken.isEmpty()) draftToken = settings.pageAccessToken
    }

    val postPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onPermissionUpdated()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Option A: In-App Facebook ID Login (No external apps needed)
        item {
            SetupStepCard(
                icon = Icons.AutoMirrored.Filled.Login,
                title = "In-App Facebook ID Session",
                description = "Sign in to your Facebook account directly inside the FB ID tab—no Messenger, Facebook, or Facebook Lite installation needed.",
                isCompleted = systemState.isInAppFbLoggedIn,
                completedLabel = "Logged In",
                actionLabel = "Open In-App FB Login",
                actionTestTag = "setup_open_in_app_fb",
                onActionClick = onOpenInAppFacebook
            )
        }

        // Option B: Standalone Facebook Page API Mode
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (settings.hasPageCredentials) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Api,
                                        contentDescription = null,
                                        tint = if (settings.hasPageCredentials) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.page_api_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (settings.hasPageCredentials) {
                            Switch(
                                checked = settings.pageApiEnabled,
                                onCheckedChange = onTogglePageApiMode,
                                modifier = Modifier.testTag("page_api_switch")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.page_api_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (settings.hasPageCredentials) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = settings.pageName.ifBlank { "Connected Page" },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Page ID: ${settings.pageId} • " +
                                            if (systemState.isPageServiceRunning) "Polling active" else "Standby",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                TextButton(
                                    onClick = onDisconnectPage,
                                    modifier = Modifier.testTag("disconnect_page_button")
                                ) {
                                    Text("Disconnect", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draftPageId,
                        onValueChange = { draftPageId = it },
                        label = { Text("Facebook Page ID") },
                        placeholder = { Text("e.g. 104298371234567") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_id_input")
                    )

                    OutlinedTextField(
                        value = draftToken,
                        onValueChange = { draftToken = it },
                        label = { Text("Page Access Token") },
                        placeholder = { Text("EAAG...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_token_input")
                    )

                    Button(
                        onClick = { onConnectPage(draftPageId, draftToken) },
                        enabled = !isVerifyingPage && draftPageId.isNotBlank() && draftToken.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("connect_page_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isVerifyingPage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying Page Token…")
                        } else {
                            Text(if (settings.hasPageCredentials) "Update & Verify Page" else "Connect Page & Start")
                        }
                    }
                }
            }
        }

        // Option C: Notification Listener Access (For personal Messenger)
        item {
            SetupStepCard(
                icon = Icons.Default.Security,
                title = stringResource(R.string.step_1_title),
                description = stringResource(R.string.step_1_desc),
                isCompleted = systemState.isNotificationAccessGranted,
                completedLabel = stringResource(R.string.step_1_done),
                actionLabel = stringResource(R.string.step_1_action),
                actionTestTag = "setup_notification_access_button",
                onActionClick = {
                    NotificationHelper.openNotificationListenerSettings(context)
                }
            )
        }

        // Post Notifications Permission (Android 13+)
        item {
            SetupStepCard(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.step_2_title),
                description = stringResource(R.string.step_2_desc),
                isCompleted = systemState.hasPostNotificationPermission,
                completedLabel = stringResource(R.string.step_1_done),
                actionLabel = stringResource(R.string.step_2_action),
                actionTestTag = "setup_post_notifications_button",
                onActionClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onPermissionUpdated()
                    }
                }
            )
        }

        // Optional External Apps
        if (systemState.installedApps.anyInstalled) {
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
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.step_3_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = stringResource(R.string.step_3_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (systemState.installedApps.messengerInstalled) {
                                OutlinedButton(
                                    onClick = { onOpenSpecificApp(SupportedPackages.MESSENGER) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("setup_open_messenger")
                                ) {
                                    Text("Open Messenger")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (systemState.installedApps.messengerLiteInstalled) {
                                OutlinedButton(
                                    onClick = { onOpenSpecificApp(SupportedPackages.MESSENGER_LITE) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("setup_open_messenger_lite")
                                ) {
                                    Text("Open Messenger Lite")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (systemState.installedApps.facebookInstalled) {
                                OutlinedButton(
                                    onClick = { onOpenSpecificApp(SupportedPackages.FACEBOOK) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("setup_open_facebook")
                                ) {
                                    Text("Open Facebook")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Honest Explainer Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.how_it_works_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.how_it_works_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    isCompleted: Boolean,
    completedLabel: String,
    actionLabel: String,
    actionTestTag: String,
    onActionClick: () -> Unit
) {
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Default.CheckCircle else icon,
                                contentDescription = null,
                                tint = if (isCompleted) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = completedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onActionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(actionTestTag),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (isCompleted) actionLabel else actionLabel)
            }
        }
    }
}
