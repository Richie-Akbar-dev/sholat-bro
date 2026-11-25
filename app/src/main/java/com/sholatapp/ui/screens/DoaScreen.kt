package com.sholatapp.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.sholatapp.model.DoaCategory
import com.sholatapp.model.DoaItem
import com.sholatapp.ui.theme.MubinColors

private object DoaMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val HeroTextMuted = Color(0xFFE1E9E3)
    val GoldSoft = Color(0xFFF4E9C8)
    val MintSoft = Color(0xFFE8F2EB)
    val Favorite = Color(0xFFB64B46)
}

/**
 * Local Kumpulan Doa. Search, categories, favorites, and accordion state stay
 * on-device; this visual migration intentionally does not change DoaData.
 */
@Composable
fun DoaScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("doa_favorites", Context.MODE_PRIVATE)
    }
    var selectedCategory by remember { mutableStateOf<DoaCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val allDoa = remember { DoaData.getAllDoa() }

    // Favorite status is Compose state so a local SharedPreferences mutation
    // updates only this surface and remains available on the next launch.
    var favoriteIds by remember {
        mutableStateOf(
            allDoa.mapNotNull { item ->
                item.id.takeIf { preferences.getBoolean("fav_$it", false) }
            }.toSet()
        )
    }

    val filteredDoa = remember(selectedCategory, searchQuery, favoriteIds) {
        allDoa
            .asSequence()
            .filter { item -> selectedCategory == null || item.category == selectedCategory }
            .filter { item ->
                searchQuery.isBlank() || item.matchesLocalSearch(searchQuery)
            }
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
            preferences.edit().putBoolean("fav_${item.id}", isFavorite).apply()
            favoriteIds = if (isFavorite) favoriteIds + item.id else favoriteIds - item.id
        }
    )
}

/**
 * Stateless visual surface for debug-only previews. Device storage and any
 * production navigation stay in [DoaScreen].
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DoaMubinColors.Canvas)
    ) {
        DoaHero(
            allDoaCount = allDoaCount,
            searchQuery = searchQuery,
            onBack = onBack,
            onSearchQueryChange = onSearchQueryChange,
            onClearSearch = onClearSearch
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            DoaCategoryFilters(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected
            )

            Text(
                text = if (searchQuery.isBlank()) {
                    "${filteredDoa.size} doa tersedia"
                } else {
                    "${filteredDoa.size} hasil untuk “$searchQuery”"
                },
                style = MaterialTheme.typography.labelMedium,
                color = DoaMubinColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredDoa.isEmpty()) {
                item {
                    DoaEmptyState(searchQuery = searchQuery)
                }
            } else {
                items(filteredDoa, key = { it.id }) { item ->
                    DoaCard(
                        item = item,
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DoaHero(
    allDoaCount: Int,
    searchQuery: String,
    onBack: (() -> Unit)?,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(DoaMubinColors.Hero)
    ) {
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(DoaMubinColors.Gold),
            contentScale = ContentScale.Crop,
            alpha = 0.04f,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zikir & Doa",
                        style = MaterialTheme.typography.labelMedium,
                        color = DoaMubinColors.Gold,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "Kumpulan Doa",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$allDoaCount doa terpilih untuk ketenangan batin",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoaMubinColors.HeroTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(17.dp))
            Surface(
                color = DoaMubinColors.Card,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Cari doa harian...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DoaMubinColors.TextSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = DoaMubinColors.Hero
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
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) DoaMubinColors.Gold else DoaMubinColors.CardBorder
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) DoaMubinColors.Hero else DoaMubinColors.TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DoaEmptyState(searchQuery: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DoaMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DoaMubinColors.CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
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
    onToggleFavorite: () -> Unit
) {
    var expanded by remember(item.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = DoaMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DoaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoaCategoryLabel(category = item.category)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (item.isFavorite) "Hapus dari favorit" else "Simpan sebagai favorit",
                        tint = if (item.isFavorite) DoaMubinColors.Favorite else DoaMubinColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = DoaMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.latin,
                style = MaterialTheme.typography.bodySmall,
                color = DoaMubinColors.TextSecondary,
                fontStyle = FontStyle.Italic,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.sp
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
            ) {
                DoaExpandedContent(item = item)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(
                        text = if (expanded) "Tutup" else "Buka",
                        style = MaterialTheme.typography.labelMedium,
                        color = DoaMubinColors.Hero,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = DoaMubinColors.Hero,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DoaCategoryLabel(category: DoaCategory) {
    Surface(
        color = when (category) {
            DoaCategory.SHOLAT, DoaCategory.LAINNYA -> DoaMubinColors.GoldSoft
            else -> DoaMubinColors.MintSoft
        },
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = category.displayName,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = DoaMubinColors.Hero,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DoaExpandedContent(item: DoaItem) {
    Column(modifier = Modifier.padding(top = 14.dp)) {
        Surface(
            color = DoaMubinColors.Canvas,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DoaMubinColors.Gold.copy(alpha = 0.22f))
        ) {
            Text(
                text = item.arabic,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = QuranArabicFont,
                    fontSize = 28.sp,
                    lineHeight = 44.sp
                ),
                color = DoaMubinColors.TextPrimary,
                textAlign = TextAlign.End,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        DoaDetailLabel(label = "Transliterasi")
        Text(
            text = item.latin,
            style = MaterialTheme.typography.bodyMedium,
            color = DoaMubinColors.Hero,
            fontStyle = FontStyle.Italic,
            lineHeight = 23.sp,
            modifier = Modifier.padding(top = 3.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        DoaDetailLabel(label = "Arti")
        Text(
            text = item.translation,
            style = MaterialTheme.typography.bodyMedium,
            color = DoaMubinColors.TextSecondary,
            lineHeight = 22.sp,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun DoaDetailLabel(label: String) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = DoaMubinColors.Gold,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp
    )
}

private fun DoaItem.matchesLocalSearch(query: String): Boolean {
    val normalizedQuery = query.trim().lowercase()
    return title.lowercase().contains(normalizedQuery) ||
        latin.lowercase().contains(normalizedQuery) ||
        translation.lowercase().contains(normalizedQuery)
}
