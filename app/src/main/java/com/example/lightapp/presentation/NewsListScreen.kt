package com.example.lightapp.presentation

import android.app.Activity
import android.icu.util.Calendar
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.lightapp.data.NewsItem
import kotlin.math.abs
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NewsListScreen(
    viewModel: NewsViewModel,
    showFavoritesOnly: Boolean,
    onNewsClick: (NewsItem) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val filteredNews by viewModel.filteredNews.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val dateFrom by viewModel.dateFrom.collectAsState()
    val dateTo by viewModel.dateTo.collectAsState()
    val context = LocalContext.current
    val displayedNews = if (showFavoritesOnly) {
        filteredNews.filter { it.id in favorites }
    } else {
        filteredNews
    }
    

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val categories = listOf("Все", "Конкурсы", "Расписание", "Кванториумы", "IT-Куб", "Методические")
    val listState = rememberLazyListState()

    val reachedBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) false
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 3
            }
        }
    }

    LaunchedEffect(reachedBottom) {
        if (reachedBottom && !state.isLoadingNextPage && !state.isLastPage) {
            viewModel.loadNextPage()
        }
    }

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        }
                        val from = cal.timeInMillis
                        val to = dateTo ?: (from + 24 * 60 * 60 * 1000 - 1)
                        viewModel.setDateFilter(from, to)
                        showStartDatePicker = false
                        showEndDatePicker = true
                    }
                }) { Text("Далее") }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("Отмена") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                        }
                        val to = cal.timeInMillis
                        val from = dateFrom ?: to
                        viewModel.setDateFilter(from, to)
                        showEndDatePicker = false
                    }
                }) { Text("Готово") }
            },
            dismissButton = { TextButton(onClick = { showEndDatePicker = false }) { Text("Отмена") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(if (showFavoritesOnly) "Избранное" else "Новости ЦДЮТТ") },
                    actions = {
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Переключить тему",
                                tint = Color.White
                            )
                        }
                        if (!showFavoritesOnly) {
                            IconButton(onClick = { showStartDatePicker = true }) {
                                Icon(Icons.Filled.DateRange, contentDescription = "Фильтр по дате",
                                    tint = if (dateFrom != null && dateTo != null) Color.Yellow else Color.White)
                            }
                            if (dateFrom != null && dateTo != null) {
                                IconButton(onClick = { viewModel.setDateFilter(null, null) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Сбросить фильтр")
                                }
                            }
                        }
                        IconButton(onClick = { (context as Activity).finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Выход", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = Color.White
                    )
                )
                if (!showFavoritesOnly) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Поиск по новостям...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category || (category == "Все" && selectedCategory == null),
                                onClick = { viewModel.onCategorySelected(category) },
                                label = { Text(category) }
                            )
                        }
                    }
                    if (dateFrom != null && dateTo != null) {
                        Text(
                            text = "Фильтр: ${formatDate(dateFrom!!)} – ${formatDate(dateTo!!)}",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.error ?: "Произошла неизвестная ошибка",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.refresh() }) {
                            Text("Повторить загрузку")
                        }
                    }
                }
            }
            else -> {
                val viewportHeight = remember { mutableStateOf(0) }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .padding(padding)
                        .onSizeChanged { size -> viewportHeight.value = size.height }
                ) {
                    itemsIndexed(items = displayedNews, key = { _, item -> item.id }) { index, newsItem ->
                        val scaleAndAlpha by remember {
                            derivedStateOf {
                                val layoutInfo = listState.layoutInfo
                                val itemInfo = layoutInfo.visibleItemsInfo.find { it.key == newsItem.id }
                                if (itemInfo != null && viewportHeight.value > 0) {
                                    val centerY = itemInfo.offset + itemInfo.size / 2
                                    val viewportCenter = viewportHeight.value / 2
                                    val distanceFromCenter = abs(centerY - viewportCenter).toFloat()
                                    val maxDistance = viewportHeight.value.toFloat() / 2
                                    val factor = min(distanceFromCenter / maxDistance, 1f)
                                    val scale = 1f - factor * 0.1f
                                    val alpha = 1f - factor * 0.7f
                                    Pair(scale, alpha)
                                } else Pair(1f, 1f)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .animateItemPlacement(animationSpec = tween(300))
                                .scale(scaleAndAlpha.first)
                                .alpha(scaleAndAlpha.second)
                        ) {
                            NewsCard(
                                news = newsItem,
                                isFavorite = newsItem.id in favorites,
                                onToggleFavorite = { viewModel.toggleFavorite(newsItem.id) },
                                onClick = { onNewsClick(newsItem) }
                            )
                        }
                    }
                    if (state.isLoadingNextPage) {
                        item { Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(modifier = Modifier.size(24.dp)) } }
                    }
                    if (!state.isLastPage && !state.isLoadingNextPage && state.news.isNotEmpty()) {
                        item { Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { TextButton(onClick = { viewModel.loadNextPage() }) { Text("Загрузить ещё") } } }
                    }
                }
            }
        }
    }
}

@Composable
fun NewsCard(news: NewsItem, isFavorite: Boolean, onToggleFavorite: () -> Unit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (!news.imageUrl.isNullOrEmpty()) {
                AsyncImage(model = news.imageUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(text = news.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = news.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val sourceIcon = when {
                    news.sourceName.contains("Сайт", ignoreCase = true) -> Icons.Filled.Home
                    news.sourceName.contains("ВК", ignoreCase = true) -> Icons.Filled.Phone
                    news.sourceName.contains("Telegram", ignoreCase = true) -> Icons.Filled.MailOutline
                    else -> Icons.Filled.Home
                }
                Icon(imageVector = sourceIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = news.sourceName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(24.dp)) {
                    Icon(imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "Избранное", tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = formatDate(news.date), style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}