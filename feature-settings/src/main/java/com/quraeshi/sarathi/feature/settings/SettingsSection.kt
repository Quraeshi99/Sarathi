package com.quraeshi.sarathi.feature.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector

/** Sections of the settings shell, matching docs/DESIGN.md. */
enum class SettingsSection(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
) {
    ASSISTANT_IDENTITY(
        titleRes = R.string.settings_section_identity,
        descriptionRes = R.string.settings_section_identity_description,
        icon = Icons.Filled.Person,
    ),
    MEMORY(
        titleRes = R.string.settings_section_memory,
        descriptionRes = R.string.settings_section_memory_description,
        icon = Icons.Filled.Favorite,
    ),
    APPEARANCE(
        titleRes = R.string.settings_section_appearance,
        descriptionRes = R.string.settings_section_appearance_description,
        icon = Icons.Filled.Face,
    ),
    PERMISSIONS(
        titleRes = R.string.settings_section_permissions,
        descriptionRes = R.string.settings_section_permissions_description,
        icon = Icons.Filled.Notifications,
    ),
    PROVIDERS(
        titleRes = R.string.settings_section_providers,
        descriptionRes = R.string.settings_section_providers_description,
        icon = Icons.Filled.Lock,
    ),
    MODELS(
        titleRes = R.string.settings_section_models,
        descriptionRes = R.string.settings_section_models_description,
        icon = Icons.Filled.Star,
    ),
    VAULT(
        titleRes = R.string.settings_section_vault,
        descriptionRes = R.string.settings_section_vault_description,
        icon = Icons.Filled.Lock,
    ),
    AVATAR(
        titleRes = R.string.settings_section_avatar,
        descriptionRes = R.string.settings_section_avatar_description,
        icon = Icons.Filled.Face,
    ),
    SCHEDULED(
        titleRes = R.string.settings_section_scheduled,
        descriptionRes = R.string.settings_section_scheduled_description,
        icon = Icons.Filled.DateRange,
    ),
    SAFETY(
        titleRes = R.string.settings_section_safety,
        descriptionRes = R.string.settings_section_safety_description,
        icon = Icons.Filled.Warning,
    ),
    SCREEN_DEBUG(
        titleRes = R.string.settings_section_screen_debug,
        descriptionRes = R.string.settings_section_screen_debug_description,
        icon = Icons.Filled.Search,
    ),
    PRIVACY(
        titleRes = R.string.settings_section_privacy,
        descriptionRes = R.string.settings_section_privacy_description,
        icon = Icons.Filled.Info,
    ),
    DATA_FLOW(
        titleRes = R.string.settings_section_data_flow,
        descriptionRes = R.string.settings_section_data_flow_description,
        icon = Icons.Filled.Info,
    ),
    ABOUT(
        titleRes = R.string.settings_section_about,
        descriptionRes = R.string.settings_section_about_description,
        icon = Icons.Filled.Info,
    ),
}
