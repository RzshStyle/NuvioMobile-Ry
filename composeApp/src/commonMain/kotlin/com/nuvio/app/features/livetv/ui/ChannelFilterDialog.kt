package com.nuvio.app.features.livetv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.livetv.data.LiveTvRepository
import com.nuvio.app.features.livetv.model.GroupPrefixFilter
import com.nuvio.app.features.livetv.model.LiveTvSettings
import com.nuvio.app.features.settings.SettingsSwitchRow
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_cancel
import nuvio.composeapp.generated.resources.action_save
import nuvio.composeapp.generated.resources.livetv_filter_add
import nuvio.composeapp.generated.resources.livetv_filter_add_placeholder
import nuvio.composeapp.generated.resources.livetv_filter_channels
import nuvio.composeapp.generated.resources.livetv_filter_clear
import nuvio.composeapp.generated.resources.livetv_filter_description
import nuvio.composeapp.generated.resources.livetv_filter_hide_mode
import nuvio.composeapp.generated.resources.livetv_filter_hide_mode_description
import nuvio.composeapp.generated.resources.livetv_filter_loading
import nuvio.composeapp.generated.resources.livetv_filter_none_found
import nuvio.composeapp.generated.resources.livetv_filter_row_hide
import nuvio.composeapp.generated.resources.livetv_filter_row_keep
import nuvio.composeapp.generated.resources.livetv_filter_row_off
import nuvio.composeapp.generated.resources.livetv_filter_title
import nuvio.composeapp.generated.resources.livetv_filter_typed
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The Channel filter row's description: off, or which tags are kept or hidden. */
@Composable
internal fun channelFilterSummary(s: LiveTvSettings): String {
    val tags = GroupPrefixFilter.parseTags(s.groupFilterTags)
    return when {
        s.groupFilterMode == GroupPrefixFilter.OFF || tags.isEmpty() -> stringResource(Res.string.livetv_filter_row_off)
        s.groupFilterMode == GroupPrefixFilter.HIDE -> stringResource(Res.string.livetv_filter_row_hide, tags.joinToString(", "))
        else -> stringResource(Res.string.livetv_filter_row_keep, tags.joinToString(", "))
    }
}

/**
 * Live TV settings › Channel filter: the tags found at the start of your group names ("UK" in
 * "UK | Sports", "4K" in "4K| UHD 3840P") to tick, plus any you type. Ticked tags are kept
 * (or, with "Hide ticked tags instead", left out). Saving reads the channel list again.
 */
@Composable
internal fun ChannelFilterDialog(settings: LiveTvSettings, onDismiss: () -> Unit) {
    val tokens = MaterialTheme.nuvio
    var hideMode by remember { mutableStateOf(settings.groupFilterMode == GroupPrefixFilter.HIDE) }
    val chosen = remember { mutableStateListOf<String>().apply { addAll(GroupPrefixFilter.parseTags(settings.groupFilterTags)) } }
    var detected by remember { mutableStateOf<List<Pair<String, Int>>?>(null) }
    var typed by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { detected = runCatching { LiveTvRepository.groupTags() }.getOrDefault(emptyList()) }

    val detectedTags = detected.orEmpty()
    val detectedNames = detectedTags.mapTo(HashSet()) { it.first }
    val rows: List<Pair<String, Int?>> = chosen.filter { it !in detectedNames }.map { it to null } + detectedTags.map { it.first to it.second }

    DialogSurface(onDismissRequest = onDismiss, title = stringResource(Res.string.livetv_filter_title)) {
        Text(stringResource(Res.string.livetv_filter_description), style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary)
        SettingsSwitchRow(
            title = stringResource(Res.string.livetv_filter_hide_mode),
            description = stringResource(Res.string.livetv_filter_hide_mode_description),
            checked = hideMode, isTablet = false, horizontalPadding = 0.dp,
            onCheckedChange = { hideMode = it },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NuvioInputField(
                value = typed, onValueChange = { typed = it },
                placeholder = stringResource(Res.string.livetv_filter_add_placeholder),
                modifier = Modifier.weight(1f),
            )
            DialogButton(
                text = stringResource(Res.string.livetv_filter_add),
                enabled = typed.isNotBlank(),
                onClick = {
                    GroupPrefixFilter.parseTags(typed).forEach { if (it !in chosen) chosen += it }
                    typed = ""
                },
            )
        }
        Column(modifier = Modifier.weight(1f, fill = false).heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            when {
                detected == null -> Text(stringResource(Res.string.livetv_filter_loading), style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
                rows.isEmpty() -> Text(stringResource(Res.string.livetv_filter_none_found), style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
            }
            rows.forEach { (tag, count) ->
                SettingsSwitchRow(
                    title = tag,
                    description = if (count == null) stringResource(Res.string.livetv_filter_typed)
                        else pluralStringResource(Res.plurals.livetv_filter_channels, count, count),
                    checked = tag in chosen, isTablet = false, horizontalPadding = 0.dp,
                    onCheckedChange = { on -> if (on) { if (tag !in chosen) chosen += tag } else chosen.remove(tag) },
                )
            }
        }
        DialogButtons {
            if (chosen.isNotEmpty()) DialogButton(text = stringResource(Res.string.livetv_filter_clear), onClick = { chosen.clear() })
            DialogButton(text = stringResource(Res.string.action_cancel), onClick = onDismiss)
            DialogButton(
                text = stringResource(Res.string.action_save),
                style = DialogButtonStyle.Primary,
                onClick = {
                    val tags = chosen.toList()
                    val mode = when {
                        tags.isEmpty() -> GroupPrefixFilter.OFF
                        hideMode -> GroupPrefixFilter.HIDE
                        else -> GroupPrefixFilter.KEEP
                    }
                    if (mode != settings.groupFilterMode || GroupPrefixFilter.joinTags(tags) != GroupPrefixFilter.joinTags(GroupPrefixFilter.parseTags(settings.groupFilterTags))) {
                        LiveTvRepository.applyGroupFilter(mode, tags)
                    }
                    onDismiss()
                },
            )
        }
    }
}
