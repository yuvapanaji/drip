package com.srini.drip.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.srini.drip.notify.Reminders
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srini.drip.BuildConfig
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.data.ThemeMode
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.updateStatusText
import com.srini.drip.update.UpdateState
import androidx.activity.compose.LocalActivity
import kotlinx.coroutines.launch

/** Drip's privacy policy (docs/privacy.html, served by GitHub Pages). Play requires a link inside the app. */
private const val PRIVACY_POLICY_URL = "https://yuvapanaji.github.io/drip/privacy.html"

@Composable
fun SettingsScreen(onBack: () -> Unit, onReplayIntro: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as DripApp).container
    val store = container.settings
    val settings by store.settings.collectAsStateWithLifecycle(initialValue = Settings())
    val scope = rememberCoroutineScope()
    val ink = MaterialTheme.colorScheme.onBackground
    var confirmReset by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf(false) }
    // Android 13+: ask for notification permission only when the reminder is switched on.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { store.setReminders(granted) }
        if (granted) Reminders.schedule(context)
    }

    MenuScaffold(title = "Settings", onBack = onBack) {
        Section("Feel")
        ToggleRow(DripIcons.Sound, "Sound", "Soft drips and chimes, made on the fly", settings.sound) {
            scope.launch { store.setSound(it) }
            if (it) container.sound.apply { enabled = true }.pop()
        }
        ToggleRow(DripIcons.Vibrate, "Haptics", "A light tick with every drop", settings.haptics) { scope.launch { store.setHaptics(it) } }
        ToggleRow(DripIcons.Wave, "Tilt slosh", "Paint sways gently when you tilt your phone", settings.slosh) { scope.launch { store.setSlosh(it) } }
        ToggleRow(DripIcons.Bell, "Daily reminder", "A friendly nudge at 6 pm, only if you haven't played yet", settings.reminders) { on ->
            if (!on) {
                scope.launch { store.setReminders(false) }
                Reminders.cancel(context)
            } else if (Reminders.canNotify(context)) {
                scope.launch { store.setReminders(true) }
                Reminders.schedule(context)
            } else {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        Section("Help")
        ToggleRow(
            DripIcons.Eye,
            "Assist mode",
            "Shows the live match and hints like \"needs more yellow\". Great for learning or color blindness. Daily scores get a small marker.",
            settings.assist,
        ) { scope.launch { store.setAssist(it) } }

        Section("Look")
        ThemePicker(settings.theme) { scope.launch { store.setTheme(it) } }

        Section("More")
        container.updater?.let { updater ->
            // Beta build only: see the version and check for an update by hand.
            val updateState by updater.state.collectAsStateWithLifecycle()
            val activity = LocalActivity.current
            ActionRow(DripIcons.Sparkle, "Updates", updateStatusText(updateState, BuildConfig.VERSION_NAME)) {
                if (updateState is UpdateState.Available || updateState is UpdateState.NeedsPermission) {
                    activity?.let { updater.install(it) }
                } else {
                    updater.check(force = true)
                }
            }
        }
        ActionRow(DripIcons.Play, "Replay the intro", null, onClick = onReplayIntro)
        ActionRow(DripIcons.Shield, "Privacy policy", "Nothing leaves your phone. Tap to read the full policy") {
            // Opens in the phone's browser, so Drip itself still needs no internet permission.
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))) }
        }
        ActionRow(DripIcons.Book, "Font licenses", "Fredoka and Nunito, SIL Open Font License") { showLicenses = true }
        ActionRow(DripIcons.Trash, "Reset all data", if (resetDone) "All clear. Fresh start!" else "History, streaks, best scores and saved games") {
            confirmReset = true
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Drip ${BuildConfig.VERSION_NAME}\nNo ads, no accounts, no tracking. Works fully offline.",
            style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset everything?",
            body = "This deletes your history, streaks, best scores and saved games. This can't be undone.",
            confirm = "Reset",
            onConfirm = {
                confirmReset = false
                scope.launch {
                    container.resetAllData()
                    resetDone = true
                }
            },
            onDismiss = { confirmReset = false },
        )
    }
    if (showLicenses) {
        LicensesDialog(onDismiss = { showLicenses = false })
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(18.dp))
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        modifier = Modifier.semantics { heading() }.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun RowShell(icon: ImageVector, title: String, subtitle: String?, modifier: Modifier, trailing: @Composable () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.65f))
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
private fun ToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    RowShell(
        icon, title, subtitle,
        Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    ) { DripSwitch(checked) }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    RowShell(icon, title, subtitle, Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Icon(DripIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
    }
}

/** A soft pill switch whose knob springs across. */
@Composable
private fun DripSwitch(checked: Boolean) {
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val track by animateColorAsState(if (checked) ink else ink.copy(alpha = 0.18f), label = "track")
    val x by animateDpAsState(if (checked) 22.dp else 2.dp, spring(dampingRatio = 0.5f, stiffness = 500f), label = "knob")
    Box(Modifier.size(width = 52.dp, height = 32.dp).clip(RoundedCornerShape(50)).background(track)) {
        Box(
            Modifier
                .offset(x = x, y = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(if (checked) paper else Color.White),
        )
    }
}

@Composable
private fun ThemePicker(current: ThemeMode, onPick: (ThemeMode) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark").forEach { (mode, label) ->
            val selected = mode == current
            val bg by animateColorAsState(if (selected) ink else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .selectable(selected = selected, role = Role.RadioButton) { onPick(mode) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) paper else ink)
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(32.dp)).background(paper).padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = ink.copy(alpha = 0.8f))
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DripPill("Cancel", container = ink.copy(alpha = 0.08f), content = ink, onClick = onDismiss, modifier = Modifier.weight(1f))
                DripPill(confirm, container = Color(0xFFD64545), content = Color.White, onClick = onConfirm, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val text = remember { readLicenses(context) }
    val ink = MaterialTheme.colorScheme.onSurface
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surface).padding(20.dp)) {
            Text("Font licenses", style = MaterialTheme.typography.headlineSmall, color = ink)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.weight(1f, fill = false).heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(text, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f))
            }
            Spacer(Modifier.height(14.dp))
            DripPill("Close", container = ink, content = MaterialTheme.colorScheme.surface, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun readLicenses(context: Context): String = listOf("Fredoka", "Nunito").joinToString("\n\n") { name ->
    val body = runCatching { context.assets.open("licenses/$name-OFL.txt").bufferedReader().use { it.readText() } }.getOrDefault("")
    "$name\n\n$body"
}
