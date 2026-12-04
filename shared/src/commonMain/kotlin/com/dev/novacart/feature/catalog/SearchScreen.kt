package com.dev.novacart.feature.catalog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.NovaBackButton
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.SectionLabel
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.util.formatRupees

/**
 * Search: the field is focused on open, suggestions expand in as you type with
 * the matched text in bold, and recent/trending terms are one tap away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(onBack: () -> Unit, onResult: (String) -> Unit, onProduct: (String) -> Unit, viewModel: SearchViewModel) {
    val state by viewModel.state.collectAsState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(end = NovaSpace.lg, top = NovaSpace.xs), verticalAlignment = Alignment.CenterVertically) {
            NovaBackButton(onBack)
            OutlinedTextField(
                value = state.text,
                onValueChange = viewModel::onText,
                modifier = Modifier.weight(1f).focusRequester(focus),
                placeholder = { Text("Try linen, runner, watch") },
                singleLine = true,
                shape = NovaShape.pill,
                leadingIcon = { Icon(NovaIcons.Search, contentDescription = null, tint = NovaTheme.colors.muted) },
                trailingIcon = {
                    if (state.text.isNotEmpty()) NovaIconButton(NovaIcons.Close, "Clear search", { viewModel.onText("") })
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.submit(onResult) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NovaTheme.colors.accent,
                    unfocusedBorderColor = NovaTheme.colors.line,
                    focusedContainerColor = NovaTheme.colors.surface,
                    unfocusedContainerColor = NovaTheme.colors.surface,
                ),
            )
        }
        LazyColumn(contentPadding = PaddingValues(NovaSpace.lg)) {
            item {
                AnimatedVisibility(
                    visible = state.suggestions.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column {
                        SectionLabel("Suggestions")
                        state.suggestions.forEachIndexed { index, product ->
                            Row(
                                Modifier.fillMaxWidth().enterRise(index).clip(NovaShape.sm).clickable { onProduct(product.id) }.padding(vertical = NovaSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProductImage(product.images.firstOrNull(), null, Modifier.width(48.dp).height(56.dp).clip(NovaShape.sm))
                                Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
                                    Text(highlight(product.name, state.text), style = MaterialTheme.typography.titleMedium)
                                    Text("${product.brand} · ${formatRupees(product.price)}", color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(NovaIcons.Chevron, contentDescription = null, tint = NovaTheme.colors.muted)
                            }
                            HorizontalDivider(color = NovaTheme.colors.line)
                        }
                        Text(
                            "See all results for “${state.text.trim()}”",
                            modifier = Modifier.padding(vertical = NovaSpace.md).clip(NovaShape.pill).clickable { viewModel.submit(onResult) }.padding(NovaSpace.xs),
                            color = NovaTheme.colors.accent,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
            if (state.recent.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(top = NovaSpace.md), verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Recent", Modifier.weight(1f))
                        Text(
                            "Clear",
                            modifier = Modifier.clip(NovaShape.pill).clickable(onClick = viewModel::clearRecent).padding(NovaSpace.xs),
                            color = NovaTheme.colors.muted,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                items(state.recent, key = { "recent-$it" }) { recent ->
                    Row(
                        Modifier.fillMaxWidth().animateItem().clip(NovaShape.sm).clickable { onResult(recent) }.padding(vertical = NovaSpace.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(NovaIcons.Clock, contentDescription = null, tint = NovaTheme.colors.muted)
                        Text(recent, modifier = Modifier.padding(start = NovaSpace.md).weight(1f))
                    }
                }
            }
            if (state.trending.isNotEmpty()) {
                item {
                    SectionLabel("Trending searches", Modifier.padding(top = NovaSpace.lg))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = NovaSpace.sm),
                    ) {
                        state.trending.forEach { tag -> NovaChip(tag, false, { onResult(tag) }, NovaIcons.Bolt) }
                    }
                }
            }
        }
    }
}

/** Returns [text] with every case-insensitive occurrence of [query] in bold. */
private fun highlight(text: String, query: String): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        val lower = text.lowercase()
        val target = needle.lowercase()
        while (cursor < text.length) {
            val index = lower.indexOf(target, cursor)
            if (index < 0) {
                append(text.substring(cursor))
                break
            }
            append(text.substring(cursor, index))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(index, index + target.length)) }
            cursor = index + target.length
        }
    }
}
