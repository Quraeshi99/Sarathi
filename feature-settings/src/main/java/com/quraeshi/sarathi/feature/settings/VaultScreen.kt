package com.quraeshi.sarathi.feature.settings

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import com.quraeshi.sarathi.core.model.vault.VaultAuthState
import kotlinx.coroutines.delay

/** Settings route for the encrypted credential vault, gated by biometric or device credential. */
@Composable
fun VaultRoute(
    onBack: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    LaunchedEffect(state.lockoutRemainingSeconds, state.authState) {
        if (state.authState == VaultAuthState.LOCKED_OUT) {
            delay(COOL_DOWN_TICK_MILLIS)
            viewModel.refreshLockout()
        }
    }

    VaultScreen(
        state = state,
        onBack = onBack,
        onRequestUnlock = { launchVaultAuthentication(activity, viewModel) },
        onLock = viewModel::lock,
        onSaveEntry = viewModel::saveEntry,
        onDeleteRequested = viewModel::requestDelete,
        onDeleteConfirmed = viewModel::confirmDelete,
        onDeleteCancelled = viewModel::cancelDelete,
        onClearAllRequested = viewModel::requestClearAll,
        onClearAllConfirmed = viewModel::confirmClearAll,
        onClearAllCancelled = viewModel::cancelClearAll,
        onNoticeShown = viewModel::clearNotice,
    )
}

@Suppress("LongMethod")
private fun launchVaultAuthentication(
    activity: FragmentActivity?,
    viewModel: VaultViewModel,
) {
    if (activity == null || !canAuthenticate(activity)) {
        return
    }
    val callback =
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                viewModel.onUnlocked()
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence,
            ) {
                when (errorCode) {
                    BiometricPrompt.ERROR_LOCKOUT -> viewModel.onSystemLockout(permanent = false)
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> viewModel.onSystemLockout(permanent = true)
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    -> Unit

                    else -> viewModel.onAuthFailure()
                }
            }
        }
    val prompt =
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            callback,
        )
    val infoBuilder =
        BiometricPrompt.PromptInfo
            .Builder()
            .setTitle(activity.getString(R.string.vault_auth_title))
            .setSubtitle(activity.getString(R.string.vault_auth_subtitle))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        infoBuilder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
    } else {
        @Suppress("DEPRECATION")
        infoBuilder.setDeviceCredentialAllowed(true)
    }
    prompt.authenticate(infoBuilder.build())
}

private fun canAuthenticate(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val allowed =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return manager.canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS
    }
    val deviceSecure = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    val biometric =
        manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    return deviceSecure || biometric
}

/** Vault screen: sets FLAG_SECURE and keeps all secrets inside the edit dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    state: VaultUiState,
    onBack: () -> Unit,
    onRequestUnlock: () -> Unit,
    onLock: () -> Unit,
    onSaveEntry: (String?, String, CredentialTargetType, String, String, String) -> Unit,
    onDeleteRequested: (String) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDeleteCancelled: () -> Unit,
    onClearAllRequested: () -> Unit,
    onClearAllConfirmed: () -> Unit,
    onClearAllCancelled: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureWindowEffect()
    val context = LocalContext.current
    val authAvailable = remember(context) { canAuthenticate(context) }
    var editing by remember { mutableStateOf<CredentialEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.vault_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.vault_cancel),
                        )
                    }
                },
                actions = {
                    if (!state.locked) {
                        IconButton(onClick = onLock) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.vault_lock),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (state.locked) {
            LockedVault(
                state = state,
                authAvailable = authAvailable,
                onRequestUnlock = onRequestUnlock,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            )
        } else {
            UnlockedVault(
                state = state,
                onAdd = {
                    editing = null
                    showEditor = true
                },
                onEdit = { entry ->
                    editing = entry
                    showEditor = true
                },
                onDeleteRequested = onDeleteRequested,
                onClearAllRequested = onClearAllRequested,
                onNoticeShown = onNoticeShown,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            )
        }
    }

    if (showEditor) {
        VaultEntryDialog(
            existing = editing,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSave = { label, type, target, username, password ->
                onSaveEntry(editing?.id, label, type, target, username, password)
                showEditor = false
                editing = null
            },
        )
    }

    state.confirmDeleteId?.let { id ->
        val label =
            state.entries
                .firstOrNull { entry -> entry.id == id }
                ?.label
                .orEmpty()
        ConfirmDialog(
            title = stringResource(R.string.vault_confirm_delete_title),
            body = stringResource(R.string.vault_confirm_delete_body, label),
            confirm = stringResource(R.string.vault_delete),
            onConfirm = onDeleteConfirmed,
            onDismiss = onDeleteCancelled,
        )
    }
    if (state.confirmClearAll) {
        ConfirmDialog(
            title = stringResource(R.string.vault_confirm_clear_title),
            body = stringResource(R.string.vault_confirm_clear_body),
            confirm = stringResource(R.string.vault_clear_all),
            onConfirm = onClearAllConfirmed,
            onDismiss = onClearAllCancelled,
        )
    }
}

@Composable
private fun SecureWindowEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

@Composable
private fun LockedVault(
    state: VaultUiState,
    authAvailable: Boolean,
    onRequestUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(SarathiDimens.SpacingLg),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(text = stringResource(R.string.vault_locked), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.vault_auth_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!authAvailable) {
            Text(
                text = stringResource(R.string.vault_auth_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            when (state.authState) {
                VaultAuthState.LOCKED_OUT ->
                    Text(
                        text = stringResource(R.string.vault_auth_locked_out, state.lockoutRemainingSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )

                VaultAuthState.PERMANENTLY_LOCKED ->
                    Text(
                        text = stringResource(R.string.vault_auth_permanent),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )

                VaultAuthState.ALLOWED -> Unit
            }
        }
        Button(
            onClick = onRequestUnlock,
            enabled = authAvailable && state.authState == VaultAuthState.ALLOWED,
        ) {
            Text(stringResource(R.string.vault_auth_action))
        }
        Text(
            text = stringResource(R.string.vault_security_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UnlockedVault(
    state: VaultUiState,
    onAdd: () -> Unit,
    onEdit: (CredentialEntry) -> Unit,
    onDeleteRequested: (String) -> Unit,
    onClearAllRequested: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(SarathiDimens.SpacingLg),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                Button(onClick = onAdd) { Text(stringResource(R.string.vault_add)) }
                if (state.entries.isNotEmpty()) {
                    OutlinedButton(onClick = onClearAllRequested) {
                        Text(stringResource(R.string.vault_clear_all))
                    }
                }
            }
        }
        state.notice?.let { notice ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(vaultNoticeRes(notice)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onNoticeShown) { Text(stringResource(R.string.vault_cancel)) }
                }
            }
        }
        if (state.entries.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.vault_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(items = state.entries, key = { entry -> entry.id }) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(SarathiDimens.SpacingMd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = entry.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text =
                                when (entry.targetType) {
                                    CredentialTargetType.APP ->
                                        stringResource(R.string.vault_app_target, entry.target)
                                    CredentialTargetType.WEBSITE ->
                                        stringResource(R.string.vault_website_target, entry.target)
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onEdit(entry) }) {
                        Text(stringResource(R.string.vault_edit))
                    }
                    IconButton(onClick = { onDeleteRequested(entry.id) }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.vault_delete),
                        )
                    }
                }
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun VaultEntryDialog(
    existing: CredentialEntry?,
    onDismiss: () -> Unit,
    onSave: (String, CredentialTargetType, String, String, String) -> Unit,
) {
    var label by rememberSaveable(existing?.id) { mutableStateOf(existing?.label.orEmpty()) }
    var targetType by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.targetType ?: CredentialTargetType.APP)
    }
    var target by rememberSaveable(existing?.id) { mutableStateOf(existing?.target.orEmpty()) }
    var username by rememberSaveable(existing?.id) { mutableStateOf("") }
    var password by rememberSaveable(existing?.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (existing == null) R.string.vault_add else R.string.vault_edit),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                if (existing != null) {
                    Text(
                        text = stringResource(R.string.vault_edit_secret_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { value -> label = value },
                    label = { Text(stringResource(R.string.vault_entry_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.vault_entry_type),
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                    FilterChip(
                        selected = targetType == CredentialTargetType.APP,
                        onClick = { targetType = CredentialTargetType.APP },
                        label = { Text(stringResource(R.string.vault_type_app)) },
                    )
                    FilterChip(
                        selected = targetType == CredentialTargetType.WEBSITE,
                        onClick = { targetType = CredentialTargetType.WEBSITE },
                        label = { Text(stringResource(R.string.vault_type_website)) },
                    )
                }
                OutlinedTextField(
                    value = target,
                    onValueChange = { value -> target = value },
                    label = {
                        Text(
                            stringResource(
                                if (targetType == CredentialTargetType.APP) {
                                    R.string.vault_target_app
                                } else {
                                    R.string.vault_target_website
                                },
                            ),
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { value -> username = value },
                    label = { Text(stringResource(R.string.vault_username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { value -> password = value },
                    label = { Text(stringResource(R.string.vault_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(label, targetType, target, username, password) },
                enabled = label.isNotBlank() && target.isNotBlank() && (username.isNotBlank() || password.isNotBlank()),
            ) {
                Text(stringResource(R.string.vault_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.vault_cancel)) }
        },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.vault_cancel)) } },
    )
}

private fun vaultNoticeRes(notice: VaultNotice): Int =
    when (notice) {
        VaultNotice.SAVED -> R.string.vault_notice_saved
        VaultNotice.INVALID_ENTRY -> R.string.vault_notice_invalid_entry
        VaultNotice.INVALID_SECRET -> R.string.vault_notice_invalid_secret
        VaultNotice.STORAGE_FAILED -> R.string.vault_notice_storage_failed
        VaultNotice.REMOVED -> R.string.vault_notice_removed
        VaultNotice.CLEARED -> R.string.vault_notice_cleared
    }

private const val COOL_DOWN_TICK_MILLIS = 1_000L

@Preview(showBackground = true)
@Composable
internal fun VaultScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        VaultScreen(
            state =
                VaultUiState(
                    loading = false,
                    locked = false,
                    entries =
                        listOf(
                            CredentialEntry("bank", "Bank", CredentialTargetType.APP, "com.example.bank"),
                            CredentialEntry("shop", "Shop", CredentialTargetType.WEBSITE, "example.com"),
                        ),
                ),
            onBack = {},
            onRequestUnlock = {},
            onLock = {},
            onSaveEntry = { _, _, _, _, _, _ -> },
            onDeleteRequested = {},
            onDeleteConfirmed = {},
            onDeleteCancelled = {},
            onClearAllRequested = {},
            onClearAllConfirmed = {},
            onClearAllCancelled = {},
            onNoticeShown = {},
        )
    }
}
