package com.dev.novacart.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.domain.logic.CatalogFilters
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.SortOption
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.WishlistRepository
import com.dev.novacart.feature.catalog.ListingScreen
import com.dev.novacart.feature.catalog.ListingViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUi(
    val text: String = "",
    val recent: List<String> = emptyList(),
    val suggestions: List<Product> = emptyList(),
)

class SearchViewModel(
    private val catalog: CatalogRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    private val text = MutableStateFlow("")
    val state = combine(text, preferences.preferences, catalog.catalog) { query, prefs, catalogState ->
        SearchUi(
            text = query,
            recent = prefs.recentSearches,
            suggestions = CatalogFilters.suggestions(catalogState.products, query),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUi())

    fun onText(value: String) { text.value = value }

    fun submit(onResult: (String) -> Unit) {
        val query = text.value.trim()
        if (query.isBlank()) return
        viewModelScope.launch {
            preferences.addRecentSearch(query)
            onResult(query)
        }
    }
}

@Composable
fun SearchScreen(onBack: () -> Unit, onResult: (String) -> Unit, onProduct: (String) -> Unit, viewModel: SearchViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Search", onBack = onBack)
        OutlinedTextField(
            value = state.text,
            onValueChange = viewModel::onText,
            modifier = Modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg),
            placeholder = { Text("Try linen, runner, watch") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submit(onResult) }),
            trailingIcon = {
                IconButton(onClick = { viewModel.submit(onResult) }) {
                    Icon(NovaIcons.Search, contentDescription = "Search", tint = NovaTheme.colors.ink)
                }
            },
        )
        LazyColumn(contentPadding = PaddingValues(NovaSpace.lg)) {
            if (state.suggestions.isNotEmpty()) {
                item { Text("Suggestions", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent) }
                items(state.suggestions, key = { it.id }) { product ->
                    Text(
                        product.name,
                        modifier = Modifier.fillMaxWidth().clickable { onProduct(product.id) }.padding(vertical = NovaSpace.md),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    HorizontalDivider(color = NovaTheme.colors.line)
                }
            }
            if (state.recent.isNotEmpty()) {
                item { Text("Recent", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent, modifier = Modifier.padding(top = NovaSpace.lg)) }
                items(state.recent, key = { it }) { recent ->
                    Text(
                        recent,
                        modifier = Modifier.fillMaxWidth().clickable { onResult(recent) }.padding(vertical = NovaSpace.md),
                    )
                }
            }
        }
    }
}

class SearchResultsViewModel(
    query: String,
    catalog: CatalogRepository,
    wishlist: WishlistRepository,
    private val preferences: PreferencesRepository,
) : ListingViewModel("", "Results for “$query”", catalog, wishlist, query) {
    init {
        viewModelScope.launch { preferences.addRecentSearch(query) }
    }
}

@Composable
fun SearchResultsScreen(
    onBack: () -> Unit,
    onProduct: (String) -> Unit,
    contentPadding: PaddingValues,
    viewModel: SearchResultsViewModel,
) {
    ListingScreen(onBack, onProduct, contentPadding, viewModel)
}
