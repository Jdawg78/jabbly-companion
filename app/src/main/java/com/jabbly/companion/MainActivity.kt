package com.jabbly.companion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jabbly.companion.data.AppUpdater
import com.jabbly.companion.data.UpdateState
import com.jabbly.companion.ui.JabblyViewModel
import com.jabbly.companion.ui.screens.CharactersScreen
import com.jabbly.companion.ui.screens.ChatScreen
import com.jabbly.companion.ui.screens.DiceScreen
import com.jabbly.companion.ui.screens.SessionsScreen
import com.jabbly.companion.ui.theme.JabblyTheme

data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JabblyTheme {
                JabblyCompanionApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JabblyCompanionApp(vm: JabblyViewModel = viewModel()) {
    val context = LocalContext.current
    val user by vm.user.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val characters by vm.characters.collectAsState()
    val selectedRoom by vm.selectedRoom.collectAsState()
    val chatMessages by vm.chatMessages.collectAsState()
    val diceHistory by vm.diceHistory.collectAsState()
    val authError by vm.authError.collectAsState()
    val authLoading by vm.authLoading.collectAsState()
    val inviteMessage by vm.inviteLookupMessage.collectAsState()
    val updateState by vm.updateState.collectAsState()
    val showUpdateDialog by vm.showUpdateDialog.collectAsState()

    LaunchedEffect(Unit) {
        vm.checkForUpdates(silent = true)
    }

    val tabs = remember {
        listOf(
            NavTab("Sessions", Icons.Default.Groups),
            NavTab("Characters", Icons.Default.Person),
            NavTab("Chat", Icons.Default.Forum),
            NavTab("Dice", Icons.Default.Casino),
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSignInDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jabbly Companion") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                actions = {
                    val hasUpdate = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall
                    IconButton(onClick = { vm.checkForUpdates(silent = false) }) {
                        BadgedBox(
                            badge = { if (hasUpdate) Badge() },
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "Check for updates",
                            )
                        }
                    }
                    if (user.isGuest) {
                        TextButton(onClick = { showSignInDialog = true }) {
                            Text("Sign In")
                        }
                    } else {
                        TextButton(onClick = { vm.signOut() }) {
                            Text(user.username)
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selectedTab) {
                0 -> SessionsScreen(
                    sessions = sessions,
                    inviteMessage = inviteMessage,
                    onLookupInvite = { code ->
                        vm.lookupInvite(code) { session ->
                            val url = "https://jabbly-tools.web.app/tools/tabletop.html?session=${session.id}"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    onOpenSessionInWeb = { session ->
                        val url = "https://jabbly-tools.web.app/tools/tabletop.html?session=${session.id}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                )
                1 -> CharactersScreen(
                    user = user,
                    characters = characters,
                    onPromptSignIn = { showSignInDialog = true },
                )
                2 -> ChatScreen(
                    roomId = selectedRoom,
                    messages = chatMessages,
                    onSendMessage = { vm.sendMessage(it) },
                )
                3 -> DiceScreen(
                    history = diceHistory,
                    onRoll = { count, sides, mod, label -> vm.rollDice(count, sides, mod, label) },
                )
            }
        }
    }

    if (showSignInDialog) {
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = {
                vm.clearAuthError()
                showSignInDialog = false
            },
            title = { Text("Sign in to Jabbly") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username or Email") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (!authError.isNullOrBlank()) {
                        Text(authError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !authLoading && username.isNotBlank() && password.isNotBlank(),
                    onClick = {
                        vm.signIn(username, password) {
                            showSignInDialog = false
                        }
                    },
                ) {
                    Text(if (authLoading) "Signing in…" else "Sign In")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        vm.clearAuthError()
                        showSignInDialog = false
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showUpdateDialog) {
        when (val state = updateState) {
            is UpdateState.Idle -> {}
            is UpdateState.Checking -> {
                AlertDialog(
                    onDismissRequest = { vm.dismissUpdateDialog() },
                    title = { Text("Checking for updates…") },
                    text = { CircularProgressIndicator() },
                    confirmButton = {
                        TextButton(onClick = { vm.dismissUpdateDialog() }) { Text("Close") }
                    },
                )
            }
            is UpdateState.UpToDate -> {
                AlertDialog(
                    onDismissRequest = { vm.dismissUpdateDialog() },
                    title = { Text("You're up to date") },
                    text = { Text("Jabbly Companion v${state.currentVersion} is the latest version.") },
                    confirmButton = {
                        Button(onClick = { vm.dismissUpdateDialog() }) { Text("OK") }
                    },
                )
            }
            is UpdateState.Available -> {
                AlertDialog(
                    onDismissRequest = { vm.dismissUpdateDialog() },
                    title = { Text("Update available: v${state.info.versionName}") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "Installed: v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(state.info.changelog, style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    confirmButton = {
                        if (state.info.apkDownloadUrl != null) {
                            Button(onClick = { vm.downloadAndInstallUpdate(context, state.info) }) {
                                Text("Download & Install")
                            }
                        } else {
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.info.htmlUrl)))
                                    vm.dismissUpdateDialog()
                                },
                            ) {
                                Text("View Release")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { vm.dismissUpdateDialog() }) { Text("Later") }
                    },
                )
            }
            is UpdateState.Downloading -> {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Downloading v${state.info.versionName}…") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("${(state.progress * 100).toInt()}%")
                        }
                    },
                    confirmButton = {},
                )
            }
            is UpdateState.ReadyToInstall -> {
                val needsPermission = !AppUpdater.canInstallPackages(context)
                AlertDialog(
                    onDismissRequest = { vm.dismissUpdateDialog() },
                    title = { Text("Ready to install v${state.info.versionName}") },
                    text = {
                        Text(
                            if (needsPermission) {
                                "Allow Jabbly Companion to install unknown apps in Settings, then tap Install."
                            } else {
                                "Download complete. Tap Install to update Jabbly Companion."
                            },
                        )
                    },
                    confirmButton = {
                        Button(onClick = { vm.installDownloadedUpdate(context, state.apkFile) }) {
                            Text(if (needsPermission) "Open Settings" else "Install")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { vm.dismissUpdateDialog() }) { Text("Later") }
                    },
                )
            }
            is UpdateState.Error -> {
                AlertDialog(
                    onDismissRequest = { vm.dismissUpdateDialog() },
                    title = { Text("Update check") },
                    text = { Text(state.message) },
                    confirmButton = {
                        Button(onClick = { vm.dismissUpdateDialog() }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { vm.checkForUpdates(silent = false) }) { Text("Retry") }
                    },
                )
            }
        }
    }
}
