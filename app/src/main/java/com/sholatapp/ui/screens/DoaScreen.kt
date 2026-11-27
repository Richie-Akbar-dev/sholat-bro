package com.sholatapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.data.DoaData
import com.sholatapp.data.DoaFavoriteStore
import com.sholatapp.model.DoaCategory
import com.sholatapp.model.DoaItem
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private object DoaMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFF735C00)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val HeroTextMuted = Color(0xFFC5D9D0)
    val GoldSoft = Color(0xFFFDF1BC)
    val MintSoft = Color(0xFFC6F4E1)
    val MintText = Color(0xFF174B3B)
    val GraySoft = Color(0xFFE8E8E3)
    val Favorite = Color(0xFFC62828)
    val DetailSurface = Color(0xFFF4F1EA)
}

/**
 * Local Kumpulan Doa. Search, category filters, favorites, and accordion state
 * remain entirely on-device. This layout follows the supplied Calm Premium
 * reference while retaining the existing DoaData and preference keys.
 */
@Composable
fun DoaScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<DoaCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val allDoa = remember { DoaData.getAllDoa() }
    val persistenceScope = rememberCoroutineScope()
    val favoriteWriteMutex = remember { Mutex() }
    var favoriteIds by remember(context) { mutableStateOf<Set<String>>(emptySet()) }
    // If a user taps a heart before the initial background read finishes, keep
    // that gesture authoritative while merging the rest of the saved favorites.
    var favoriteOverrides by remember(context) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var favoriteMutationVersions by remember(context) { mutableStateOf<Map<String, Long>>(emptyMap()) }

    // Favorite status remains visible Compose state, while every preference
    // read runs off the UI dispatcher.
    LaunchedEffect(context, allDoa) {
        val persistedIds = withContext(Dispatchers.IO) {
            DoaFavoriteStore.loadFavoriteIds(context, allDoa)
        }
        favoriteIds = persistedIds.toMutableSet().apply {
            favoriteOverrides.forEach { (id, isFavorite) ->
                if (isFavorite) add(id) else remove(id)
            }
        }
    }

    val filteredDoa = remember(selectedCategory, searchQuery, favoriteIds) {
        allDoa
            .asSequence()
            .filter { item -> selectedCategory == null || item.category == selectedCategory }
            .filter { item -> searchQuery.isBlank() || item.matchesLocalSearch(searchQuery) }
            .map { item -> item.copy(isFavorite = item.id in favoriteIds) }
            .toList()
    }

    DoaScreenContent(
        allDoaCount = allDoa.size,
        selectedCategory = selectedCategory,
        searchQuery = searchQuery,
        filteredDoa = filteredDoa,
        onBack = onBack,
        onCategorySelected = { category ->
            selectedCategory = if (selectedCategory == category) null else category
        },
        onSearchQueryChange = { searchQuery = it },
        onClearSearch = { searchQuery = "" },
        onToggleFavorite = { item ->
            val isFavorite = item.id !in favoriteIds
            // Update the heart on this frame; the local preference mutation is
            // serialized on IO so rapid taps retain their final visible state.
            favoriteIds = if (isFavorite) favoriteIds + item.id else favoriteIds - item.id
            favoriteOverrides = favoriteOverrides + (item.id to isFavorite)
            val mutationVersion = (favoriteMutationVersions[item.id] ?: 0L) + 1L
            favoriteMutationVersions = favoriteMutationVersions + (item.id to mutationVersion)
            persistenceScope.launch {
                withContext(Dispatchers.IO) {
                    favoriteWriteMutex.withLock {
                        if (favoriteMutationVersions[item.id] == mutationVersion) {
                            DoaFavoriteStore.saveFavorite(context, item.id, isFavorite)
                        }
                    }
                }
            }
        }
    )
}

/**
 * Stateless visual surface for debug-only previews. Storage, navigation, and
 * any production side effects remain in [DoaScreen].
 */
@Composable
internal fun DoaScreenContent(
    allDoaCount: Int,
    selectedCategory: DoaCategory?,
    searchQuery: String,
    filteredDoa: List<DoaItem>,
    onBack: (() -> Unit)?,
    onCategorySelected: (DoaCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onToggleFavorite: (DoaItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DoaMubinColors.Canvas),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DoaHeroWithSearch(
                allDoaCount = allDoaCount,
                searchQuery = searchQuery,
                onBack = onBack,
                onSearchQueryChange = onSearchQueryChange,
                onClearSearch = onClearSearch
            )
        }
        item {
            DoaCategoryFilters(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected
            )
        }
        if (filteredDoa.isEmpty()) {
            item {
                DoaEmptyState(
                    searchQuery = searchQuery,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 2.dp)
                )
            }
        } else {
            items(filteredDoa, key = { it.id }) { item ->
                DoaCard(
                    item = item,
                    initiallyExpanded = item.id == filteredDoa.firstOrNull()?.id,
                    onToggleFavorite = { onToggleFavorite(item) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun DoaHeroWithSearch(
    allDoaCount: Int,
    searchQuery: String,
    onBack: (() -> Unit)?,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            DoaHero(allDoaCount = allDoaCount, onBack = onBack)
            DoaSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                onClearSearch = onClearSearch,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 25.dp)
                    .padding(horizontal = 16.dp)
            )
        }
        // The search field intentionally overlaps the forest hero, as in the
        // reference. This spacer reserves its lower half in the list flow.
        Spacer(modifier = Modifier.height(42.dp))
    }
}

@Composable
private fun DoaHero(
    allDoaCount: Int,
    onBack: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(DoaMubinColors.Hero)
    ) {
        // The supplied production ornament stays confined to this green hero
        // and deliberately uses the approved restrained opacity.
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(DoaMubinColors.Gold),
            contentScale = ContentScale.Crop,
            alpha = 0.04f,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .size(170.dp)
                .align(Alignment.TopEnd)
                .background(DoaMubinColors.Gold.copy(alpha = 0.05f), CircleShape)
        )
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 38.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(40.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Kumpulan Doa",
                style = MaterialTheme.typography.headlineMedium,
                color = DoaMubinColors.Gold,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$allDoaCount Doa Terpilih untuk Ketenangan Batin",
                style = MaterialTheme.typography.bodyMedium,
                color = DoaMubinColors.HeroTextMuted
            )
        }
    }
}

@Composable
private fun DoaSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = DoaMubinColors.Card,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 3.dp
    ) {
        TextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            placeholder = {
                Text(
                    text = "Cari doa harian, hadis, atau Qur'an...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DoaMubinColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = DoaMubinColors.TextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = onClearSearch) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pencarian",
                            tint = DoaMubinColors.TextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DoaMubinColors.TextPrimary),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = DoaMubinColors.Card,
                unfocusedContainerColor = DoaMubinColors.Card,
                disabledContainerColor = DoaMubinColors.Card,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = DoaMubinColors.Hero
            )
        )
    }
}

@Composable
private fun DoaCategoryFilters(
    selectedCategory: DoaCategory?,
    onCategorySelected: (DoaCategory?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DoaCategoryChip(
            label = "Semua",
            selected = selectedCategory == null,
            onClick = { onCategorySelected(null) }
        )
        DoaCategory.entries.forEach { category ->
            DoaCategoryChip(
                label = category.displayName,
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) }
            )
        }
    }
}

@Composable
private fun DoaCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = if (selected) DoaMubinColors.Gold else DoaMubinColors.Card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (selected) DoaMubinColors.Gold else DoaMubinColors.CardBorder
        ),
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) DoaMubinColors.Hero else DoaMubinColors.TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DoaEmptyState(searchQuery: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DoaMubinColors.Card),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, DoaMubinColors.CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = DoaMubinColors.Gold,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Doa belum ditemukan",
                style = MaterialTheme.typography.titleMedium,
                color = DoaMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (searchQuery.isBlank()) {
                    "Pilih kategori lain untuk melihat doa yang tersedia."
                } else {
                    "Coba kata kunci lain untuk “$searchQuery”."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DoaMubinColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DoaCard(
    item: DoaItem,
    initiallyExpanded: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(item.id) { mutableStateOf(initiallyExpanded) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = DoaMubinColors.Card),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, DoaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoaCategoryLabel(category = item.category)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (item.isFavorite) "Hapus dari favorit" else "Simpan sebagai favorit",
                        tint = if (item.isFavorite) DoaMubinColors.Favorite else DoaMubinColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = DoaMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
            ) {
                DoaExpandedContent(
                    item = item,
                    onClose = { expanded = false }
                )
            }

            AnimatedVisibility(
                visible = !expanded,
                enter = fadeIn(animationSpec = tween(160)),
                exit = fadeOut(animationSpec = tween(120))
            ) {
                DoaCollapsedContent(
                    item = item,
                    onOpen = { expanded = true }
                )
            }
        }
    }
}

@Composable
private fun DoaCategoryLabel(category: DoaCategory) {
    val tone = when (category) {
        DoaCategory.BANGUN_TIDUR, DoaCategory.SHOLAT -> DoaMubinColors.GoldSoft to DoaMubinColors.GoldDark
        DoaCategory.MASJID, DoaCategory.RUMAH, DoaCategory.PERJALANAN -> DoaMubinColors.MintSoft to DoaMubinColors.MintText
        DoaCategory.MAKAN -> DoaMubinColors.GraySoft to DoaMubinColors.TextSecondary
        DoaCategory.HARIAN, DoaCategory.LAINNYA -> DoaMubinColors.GoldSoft.copy(alpha = 0.65f) to DoaMubinColors.GoldDark
    }
    Surface(
        color = tone.first,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = category.displayName,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = tone.second,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DoaCollapsedContent(
    item: DoaItem,
    onOpen: () -> Unit
) {
    Spacer(modifier = Modifier.height(5.dp))
    Text(
        text = "“${item.latin}”",
        style = MaterialTheme.typography.bodyMedium,
        color = DoaMubinColors.TextSecondary,
        lineHeight = 21.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = DoaMubinColors.GoldDark,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Bacaan & arti",
                style = MaterialTheme.typography.labelSmall,
                color = DoaMubinColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DoaOpenCloseButton(
            expanded = false,
            onClick = onOpen
        )
    }
}

@Composable
private fun DoaExpandedContent(
    item: DoaItem,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Surface(
            color = DoaMubinColors.DetailSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DoaMubinColors.Gold.copy(alpha = 0.10f))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .align(Alignment.BottomStart)
                        .background(DoaMubinColors.Gold.copy(alpha = 0.08f), CircleShape)
                )
                Text(
                    text = item.arabic,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = QuranArabicFont,
                        fontSize = 28.sp,
                        lineHeight = 48.sp
                    ),
                    color = DoaMubinColors.GoldDark,
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(15.dp))
        Text(
            text = "“${item.latin}”",
            style = MaterialTheme.typography.bodyMedium,
            color = DoaMubinColors.Hero,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            lineHeight = 23.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "“${item.translation}”",
            style = MaterialTheme.typography.bodyMedium,
            color = DoaMubinColors.TextSecondary,
            lineHeight = 23.sp
        )
        Spacer(modifier = Modifier.height(15.dp))
        Surface(
            color = DoaMubinColors.DetailSurface,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = DoaMubinColors.GoldDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Bacaan & arti",
                        style = MaterialTheme.typography.labelSmall,
                        color = DoaMubinColors.TextSecondary
                    )
                }
                DoaOpenCloseButton(
                    expanded = true,
                    onClick = onClose
                )
            }
        }
    }
}

@Composable
private fun DoaOpenCloseButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = if (expanded) DoaMubinColors.GraySoft else DoaMubinColors.MintSoft,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expanded) "Tutup" else "Buka",
                style = MaterialTheme.typography.labelSmall,
                color = DoaMubinColors.Hero,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = DoaMubinColors.Hero,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

private fun DoaItem.matchesLocalSearch(query: String): Boolean {
    val normalizedQuery = query.trim().lowercase()
    return title.lowercase().contains(normalizedQuery) ||
        arabic.contains(query.trim()) ||
        latin.lowercase().contains(normalizedQuery) ||
        translation.lowercase().contains(normalizedQuery)
}
