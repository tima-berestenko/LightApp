package com.example.lightapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lightapp.data.NewsItem
import com.example.lightapp.data.NewsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.util.Log

data class NewsUiState(
    val news: List<NewsItem> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingNextPage: Boolean = false,
    val error: String? = null,
    val isLastPage: Boolean = false
)

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory

    private val _dateFrom = MutableStateFlow<Long?>(null)
    val dateFrom: StateFlow<Long?> = _dateFrom

    private val _dateTo = MutableStateFlow<Long?>(null)
    val dateTo: StateFlow<Long?> = _dateTo


    val filteredNews: StateFlow<List<NewsItem>> = combine(
        _dateFrom, _dateTo, _uiState
    ) { from, to, state ->
        val base = state.news
        if (from != null && to != null) base.filter { it.date in from..to }
        else base
    }.combine(_searchQuery) { list, query ->
        if (query.isBlank()) list
        else list.filter { item ->
            item.title.contains(query, ignoreCase = true) ||
                    item.description.contains(query, ignoreCase = true)
        }
    }.combine(_selectedCategory) { list, category ->
        if (category == null) list
        else list.filter { item ->
            item.title.contains(category, ignoreCase = true) ||
                    item.description.contains(category, ignoreCase = true)
        }
    } .combine(_favorites) { list: List<NewsItem>, _: Set<String> -> list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {

        refresh()
    }
    fun refresh() {
        Log.d("NewsViewModel", "refresh() called")
        viewModelScope.launch {
            Log.d("NewsViewModel", "refresh: launch block started")
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.refreshNews()
            } catch (e: java.net.UnknownHostException) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        error = "Нет подключения к интернету. Проверьте сеть и повторите попытку."
                    )
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        error = "Ошибка загрузки: ${e.localizedMessage ?: "Неизвестная ошибка"}"
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.observeNews().collect { newsList ->
                _uiState.update { it.copy(news = newsList, isLoading = false) }
            }
        }
    }

    fun loadNextPage() {
        if (_uiState.value.isLoadingNextPage || _uiState.value.isLastPage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingNextPage = true) }
            val hasMore = repository.loadNextPage()
            _uiState.update {
                it.copy(isLoadingNextPage = false, isLastPage = !hasMore)
            }
        }
    }

    fun setDateFilter(from: Long?, to: Long?) {
        _dateFrom.value = from
        _dateTo.value = to
    }

    fun onSearchQueryChanged(query: String) { _searchQuery.value = query }
    fun onCategorySelected(category: String?) {
        _selectedCategory.value = if (category == "Все") null else category
    }
    fun toggleFavorite(newsId: String) {
        val current = _favorites.value.toMutableSet()
        if (current.contains(newsId)) current.remove(newsId) else current.add(newsId)
        _favorites.value = current
    }

    fun getNewsById(id: String): NewsItem? {
        return uiState.value.news.find { it.id == id }
    }

    fun isFavorite(newsId: String): Boolean = _favorites.value.contains(newsId)
}