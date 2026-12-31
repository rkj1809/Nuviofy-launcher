@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Link
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.R

internal enum class IntegrationSettingsSection {
    Hub,
    Debrid,
    Usenet,
    Tmdb,
    MdbList,
    AnimeSkip,
    Webhooks
}

@Composable
internal fun IntegrationSettingsContent(
    selectedSection: IntegrationSettingsSection,
    onSelectSection: (IntegrationSettingsSection) -> Unit,
    hubReturnSection: IntegrationSettingsSection,
    initialFocusRequester: FocusRequester?,
    hubFocusRequester: FocusRequester,
    debridFocusRequester: FocusRequester,
    usenetFocusRequester: FocusRequester,
    tmdbFocusRequester: FocusRequester,
    mdbListFocusRequester: FocusRequester,
    animeSkipFocusRequester: FocusRequester,
    autoFocusEnabled: Boolean
) {
    BackHandler(enabled = selectedSection != IntegrationSettingsSection.Hub) {
        onSelectSection(IntegrationSettingsSection.Hub)
    }
    val webhookFocus = remember { FocusRequester() }
    val hubEntryFocusRequester = when (hubReturnSection) {
        IntegrationSettingsSection.Hub ->
            initialFocusRequester ?: hubFocusRequester
        IntegrationSettingsSection.Debrid -> debridFocusRequester
        IntegrationSettingsSection.Usenet -> usenetFocusRequester
        IntegrationSettingsSection.Tmdb -> tmdbFocusRequester
        IntegrationSettingsSection.MdbList -> mdbListFocusRequester
        IntegrationSettingsSection.AnimeSkip -> animeSkipFocusRequester
        IntegrationSettingsSection.Webhooks -> webhookFocus
    }
    LaunchedEffect(selectedSection, autoFocusEnabled) {
        if (!autoFocusEnabled) return@LaunchedEffect
        val requester = when (selectedSection) {
            IntegrationSettingsSection.Hub -> hubEntryFocusRequester
            IntegrationSettingsSection.Debrid -> debridFocusRequester
            IntegrationSettingsSection.Usenet -> usenetFocusRequester
            IntegrationSettingsSection.Tmdb -> tmdbFocusRequester
            IntegrationSettingsSection.MdbList -> mdbListFocusRequester
            IntegrationSettingsSection.AnimeSkip -> animeSkipFocusRequester
            IntegrationSettingsSection.Webhooks -> webhookFocus
        }
        runCatching { requester.requestFocus() }
    }

    when (selectedSection) {
        // Tracking (Trakt, Simkl, MDBList) hidden; show Integrations directly.
        IntegrationSettingsSection.Hub -> Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsDetailHeader(
                title = stringResource(R.string.settings_integrations_section),
                subtitle = stringResource(R.string.settings_integrations_subtitle)
            )
            SettingsGroupCard(title = stringResource(R.string.settings_integrations_section)) {
                SettingsActionRow(
                    title = stringResource(R.string.debrid_title),
                    subtitle = stringResource(R.string.settings_debrid_subtitle),
                    leadingIcon = Icons.Default.CloudDownload,
                    onClick = { onSelectSection(IntegrationSettingsSection.Debrid) },
                    modifier = if (hubReturnSection == IntegrationSettingsSection.Debrid || hubReturnSection == IntegrationSettingsSection.Hub) {
                        Modifier.focusRequester(hubEntryFocusRequester)
                    } else {
                        Modifier
                    }
                )
                SettingsActionRow(
                    title = "TMDB",
                    subtitle = stringResource(R.string.settings_tmdb_subtitle),
                    leadingRawIconRes = R.raw.mdblist_tmdb,
                    onClick = { onSelectSection(IntegrationSettingsSection.Tmdb) },
                    modifier = if (hubReturnSection == IntegrationSettingsSection.Tmdb) {
                        Modifier.focusRequester(hubEntryFocusRequester)
                    } else {
                        Modifier
                    }
                )
                SettingsActionRow(
                    title = "Anime-Skip",
                    subtitle = stringResource(R.string.settings_animeskip_subtitle),
                    leadingIcon = Icons.Default.FastForward,
                    onClick = { onSelectSection(IntegrationSettingsSection.AnimeSkip) },
                    modifier = if (hubReturnSection == IntegrationSettingsSection.AnimeSkip) {
                        Modifier.focusRequester(hubEntryFocusRequester)
                    } else {
                        Modifier
                    }
                )
                SettingsActionRow(
                    title = stringResource(R.string.webhook_title),
                    subtitle = stringResource(R.string.webhook_summary),
                    leadingIcon = Icons.Default.Link,
                    onClick = { onSelectSection(IntegrationSettingsSection.Webhooks) },
                    modifier = if (hubReturnSection == IntegrationSettingsSection.Webhooks) {
                        Modifier.focusRequester(hubEntryFocusRequester)
                    } else {
                        Modifier
                    }
                )
            }
        }

        IntegrationSettingsSection.Debrid -> {
            DebridSettingsContent(
                initialFocusRequester = debridFocusRequester
            )
        }

        IntegrationSettingsSection.Usenet -> {
            UsenetSettingsContent(initialFocusRequester = usenetFocusRequester)
        }

        IntegrationSettingsSection.Tmdb -> {
            TmdbSettingsContent(
                initialFocusRequester = tmdbFocusRequester
            )
        }

        IntegrationSettingsSection.MdbList -> {
            MDBListSettingsContent(
                initialFocusRequester = mdbListFocusRequester
            )
        }

        IntegrationSettingsSection.Webhooks -> PlaybackWebhookSettings(webhookFocus)

        IntegrationSettingsSection.AnimeSkip -> {
            AnimeSkipSettingsContent(
                initialFocusRequester = animeSkipFocusRequester
            )
        }
    }
}
