package com.quraeshi.sarathi.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.profile.AssistantProfile

/** Stateful route for the user profile editor. */
@Composable
fun UserProfileRoute(
    onBack: () -> Unit,
    viewModel: UserProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.user_profile_saved)

    LaunchedEffect(state.saved) {
        if (state.saved) {
            snackbarHostState.showSnackbar(savedMessage)
            viewModel.consumeSaved()
        }
    }

    UserProfileScreen(
        state = state,
        onBack = onBack,
        onPreferredNameChange = viewModel::onPreferredNameChange,
        onCityChange = viewModel::onCityChange,
        onLanguagesChange = viewModel::onLanguagesChange,
        onAboutChange = viewModel::onAboutChange,
        onSave = viewModel::onSave,
        snackbarHostState = snackbarHostState,
    )
}

/** The user's own profile fields, separate from the assistant identity editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    state: UserProfileUiState,
    onBack: () -> Unit,
    onPreferredNameChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onLanguagesChange: (String) -> Unit,
    onAboutChange: (String) -> Unit,
    onSave: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.user_profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.loading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        ) {
            Text(
                text = stringResource(R.string.user_profile_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.profile.userPreferredName,
                onValueChange = onPreferredNameChange,
                label = { Text(stringResource(R.string.user_profile_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.profile.userCity,
                onValueChange = onCityChange,
                label = { Text(stringResource(R.string.user_profile_city)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.profile.userLanguages,
                onValueChange = onLanguagesChange,
                label = { Text(stringResource(R.string.user_profile_languages)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.profile.userAbout,
                onValueChange = onAboutChange,
                label = { Text(stringResource(R.string.user_profile_about)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.failed) {
                Text(
                    text = stringResource(R.string.user_profile_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = onSave,
                enabled = !state.saving,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = SarathiDimens.TouchTargetMin),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(SarathiDimens.SpacingLg),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.user_profile_save))
                }
            }
            Spacer(Modifier.height(SarathiDimens.SpacingLg))
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun UserProfileScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        UserProfileScreen(
            state =
                UserProfileUiState(
                    loading = false,
                    profile =
                        AssistantProfile(
                            userPreferredName = "Alex",
                            userCity = "Pune",
                            userLanguages = "Hindi, English",
                            userAbout = "Works night shifts.",
                        ),
                ),
            onBack = {},
            onPreferredNameChange = {},
            onCityChange = {},
            onLanguagesChange = {},
            onAboutChange = {},
            onSave = {},
            snackbarHostState = SnackbarHostState(),
        )
    }
}
