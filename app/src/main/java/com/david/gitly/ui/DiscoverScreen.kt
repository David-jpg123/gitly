package com.david.gitly.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.david.gitly.AppViewModel
import com.david.gitly.R
import com.david.gitly.Route
import com.david.gitly.core.PersonMatch

/** Pestaña Descubrir (dentro de Amigos): otros usuarios de Gitly ordenados por compatibilidad. */
@Composable
fun DiscoverPane(vm: AppViewModel, open: (Route) -> Unit) {
    LaunchedEffect(Unit) { vm.loadDiscover() }
    val list = vm.discover
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (!vm.settings.privacy.discoverable) item { JoinCard(vm) }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.discover_people_title), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.loadDiscover(force = true) }, enabled = !vm.discoverLoading) {
                    Icon(Icons.Outlined.Refresh, stringResource(R.string.refresh))
                }
            }
        }
        if (vm.discoverLoading) item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                if (vm.discoverChecking > 0) Text(
                    pluralStringResource(R.plurals.discover_checking, vm.discoverChecking, vm.discoverChecking),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        when {
            list == null -> {}
            list.isEmpty() && !vm.discoverLoading -> item { EmptyDiscover() }
            else -> items(list, key = { it.login }) { p ->
                PersonCard(p, onOpen = { open(Route.User(p.login)) }, onFollow = { vm.followFromDiscover(p.login) },
                    onMessage = { open(Route.Chat(p.login)) })
            }
        }
    }
}

@Composable
private fun JoinCard(vm: AppViewModel) {
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.discover_join_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.discover_join_text), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (vm.messagingEnabled) {
                Button(onClick = { vm.setDiscoverable(true) }) { Text(stringResource(R.string.discover_join_btn)) }
            } else {
                Text(stringResource(R.string.discover_needs_messaging), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = vm::enableMessaging, enabled = !vm.enablingMessaging) {
                    Text(stringResource(R.string.dm_enable_btn))
                }
            }
        }
    }
}

@Composable
private fun EmptyDiscover() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Outlined.TravelExplore, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.discover_empty), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        TextButton(onClick = { share(ctx, ctx.getString(R.string.discover_invite_text)) }) {
            Text(stringResource(R.string.discover_invite))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonCard(p: PersonMatch, onOpen: () -> Unit, onFollow: () -> Unit, onMessage: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onOpen)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar("https://github.com/${p.login}.png", 52)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.login, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (p.followsMe) Text(stringResource(R.string.discover_follows_you), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                MatchBadge(p.percent)
            }
            val reasons = buildList {
                if (p.sharedTaste.isNotEmpty()) add(stringResource(R.string.discover_shared_taste, p.sharedTaste.joinToString(", ")))
                if (p.commonStars > 0) add(pluralStringResource(R.plurals.discover_common_stars, p.commonStars, p.commonStars))
                if (p.commonFollowing > 0) add(pluralStringResource(R.plurals.discover_common_following, p.commonFollowing, p.commonFollowing))
            }
            if (reasons.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.forEach { TopicChip(it) }
                }
            }
            if (p.commonStarExamples.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("★ " + p.commonStarExamples.joinToString(" · ") { it.substringAfter('/') },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (p.iFollow) {
                    OutlinedButton(onClick = onOpen) { Text(stringResource(R.string.following_btn)) }
                    if (p.followsMe) FilledTonalButton(onClick = onMessage) { Text(stringResource(R.string.discover_message)) }
                } else {
                    FilledTonalButton(onClick = onFollow) {
                        Text(stringResource(if (p.followsMe) R.string.discover_follow_back else R.string.follow_btn))
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchBadge(percent: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.discover_match, percent), style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
