package vn.tomau.kids.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.CheerType
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ShowcaseEntry
import vn.tomau.kids.data.ShowcaseRepository
import vn.tomau.kids.data.SoundManager
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.data.secondary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun PageDetailScreen(
    page: ColoringPage,
    settings: AppSettings,
    soundManager: SoundManager,
    onStartColoring: () -> Unit,
    onToggleFavoritePage: () -> Unit,
    onSharePageRequest: () -> Unit,
    onToggleLikeShowcase: (String) -> Unit,
    onAddCheer: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = settings.language
    val isFavorite = settings.favoritePageIds.contains(page.id)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Popular, 1 = Recent
    var selectedShowcase by remember { mutableStateOf<ShowcaseEntry?>(null) }

    val allEntries = remember(page.id, settings.userShowcasePosts) {
        ShowcaseRepository.entriesForPage(page.id, settings.userShowcasePosts)
    }

    val sortedEntries = remember(allEntries, activeTab, settings.likedShowcaseIds) {
        if (activeTab == 0) {
            allEntries.sortedByDescending { entry ->
                entry.baseLikes + (if (settings.likedShowcaseIds.contains(entry.id)) 1 else 0)
            }
        } else {
            allEntries.sortedByDescending { it.createdAtMillis }
        }
    }

    val totalLikes = remember(allEntries, settings.likedShowcaseIds) {
        allEntries.sumOf { it.baseLikes + if (settings.likedShowcaseIds.contains(it.id)) 1 else 0 }
    }
    val totalCheers = remember(allEntries, settings.cheerCounts) {
        48 + allEntries.sumOf { settings.cheerCounts[it.id] ?: 0 }
    }

    val linePreviewBmp by produceState<Bitmap?>(initialValue = null, page.lineResId) {
        value = if (page.lineResId != 0) {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(context.resources, page.lineResId)
            }
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(page.cardTintColor, KidColors.PaperCream, Color(0xFFFFFBF4))
                )
            )
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero Header spanning 2 columns (matches reference screenshot structure!)
            item(span = { GridItemSpan(2) }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Hero Preview Card with floating dark capsule back/heart/share buttons
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(255.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.White)
                            .border(2.dp, page.cardTintColor, RoundedCornerShape(28.dp))
                    ) {
                        val loadedLineBmp = linePreviewBmp
                        if (loadedLineBmp != null) {
                            Image(
                                bitmap = loadedLineBmp.asImageBitmap(),
                                contentDescription = page.titleVi,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp)
                            )
                        } else if (page.lineResId == 0 && page.previewResId != 0) {
                            Image(
                                painter = painterResource(id = page.previewResId),
                                contentDescription = page.titleVi,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(18.dp)
                            )
                        }

                        // Floating top-left Back button
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC2C3E50),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .size(44.dp)
                        ) {
                            IconButton(onClick = {
                                soundManager.playClick()
                                onBack()
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }

                        // Floating top-right Favorite Heart + Share capsule
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xCC2C3E50),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .height(44.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        soundManager.playPop()
                                        onToggleFavoritePage()
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFavorite) Color(0xFFFF6B7A) else Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        soundManager.playClick()
                                        onSharePageRequest()
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Tap-to-hear bilingual badge bottom-left of hero card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = page.cardTintColor,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                                .clickable {
                                    soundManager.playPop()
                                    soundManager.speak(page.titleVi, page.titleEn, lang)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = page.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lang.pick(page.titleVi, page.titleEn),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Big Prominent "Bắt đầu tô màu" Pill CTA (exact centerpiece!)
                    Button(
                        onClick = {
                            soundManager.playCelebrate()
                            onStartColoring()
                        },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D6BFF)),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Brush,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lang.primary("Bắt đầu tô màu", "Start Coloring"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    if (lang == AppLanguage.BILINGUAL) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = page.factVi,
                            fontSize = 13.sp,
                            color = KidColors.InkSlate,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = page.factEn,
                            fontSize = 12.sp,
                            color = KidColors.MutedInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lang.primary(page.factVi, page.factEn),
                            fontSize = 13.sp,
                            color = KidColors.MutedInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Segmented Tabs: Phổ biến | Mới nhất
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFFF1E6D2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            DetailFilterTab(
                                label = lang.primary("Phổ biến", "Popular"),
                                selected = activeTab == 0,
                                onClick = { activeTab = 0; soundManager.playClick() },
                                modifier = Modifier.weight(1f)
                            )
                            DetailFilterTab(
                                label = lang.primary("Mới nhất", "Newest"),
                                selected = activeTab == 1,
                                onClick = { activeTab = 1; soundManager.playClick() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2-Column Kid Showcase Artworks
            items(sortedEntries, key = { it.id }) { entry ->
                val isLiked = settings.likedShowcaseIds.contains(entry.id)
                val likes = entry.baseLikes + (if (isLiked) 1 else 0)
                ShowcaseArtworkCard(
                    page = page,
                    entry = entry,
                    isLiked = isLiked,
                    likesCount = likes,
                    onToggleLike = {
                        soundManager.playPop()
                        onToggleLikeShowcase(entry.id)
                    },
                    onClick = {
                        soundManager.playClick()
                        selectedShowcase = entry
                    }
                )
            }
        }

        // Bottom Floating Capsule Bar (just like reference screenshot!)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xEB2C3E50),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .height(48.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(horizontal = 22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        sortedEntries.firstOrNull()?.let { selectedShowcase = it }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFFD426),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$totalCheers",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = Color(0xFF7CD4FF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$totalLikes",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    // Showcase Lightbox Dialog with Kid-Safe Cheer Stickers!
    selectedShowcase?.let { entry ->
        val isLiked = settings.likedShowcaseIds.contains(entry.id)
        val likes = entry.baseLikes + (if (isLiked) 1 else 0)
        var bmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(entry.id) {
            bmp = ShowcaseRepository.getOrRenderShowcaseBitmap(context, page, entry)
        }

        Dialog(onDismissRequest = { selectedShowcase = null }) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = KidColors.PaperCream),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(entry.avatarBgHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(entry.avatarEmoji, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = entry.authorName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate
                                )
                                entry.style?.let { st ->
                                    Text(
                                        text = lang.primary(st.labelVi, st.labelEn),
                                        fontSize = 11.sp,
                                        color = KidColors.MutedInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFECEFF1),
                            modifier = Modifier.size(34.dp)
                        ) {
                            IconButton(onClick = { selectedShowcase = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                    ) {
                        bmp?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = entry.authorName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Kid-safe preset Cheer Stickers + Heart button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CheerType.entries.forEach { cheer ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clickable {
                                        soundManager.playSparkle()
                                        onAddCheer(entry.id)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text(cheer.emoji, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = lang.primary(cheer.labelVi, cheer.labelEn),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KidColors.InkSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isLiked) Color(0xFFFFE5E8) else Color.White,
                            modifier = Modifier
                                .height(46.dp)
                                .clickable {
                                    soundManager.playPop()
                                    onToggleLikeShowcase(entry.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (isLiked) KidColors.Coral else KidColors.InkSlate
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$likes",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KidColors.InkSlate
                                )
                            }
                        }

                        Button(
                            onClick = {
                                selectedShowcase = null
                                soundManager.playCelebrate()
                                onStartColoring()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D6BFF)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(
                                text = lang.primary("Tô thử ngay!", "Color Now!"),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailFilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) KidColors.InkSlate else KidColors.MutedInk
            )
        }
    }
}

@Composable
private fun ShowcaseArtworkCard(
    page: ColoringPage,
    entry: ShowcaseEntry,
    isLiked: Boolean,
    likesCount: Int,
    onToggleLike: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var bmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.id) {
        bmp = ShowcaseRepository.getOrRenderShowcaseBitmap(context, page, entry)
    }

    val heartScale by animateFloatAsState(
        targetValue = if (isLiked) 1.22f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "heartPop"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(7.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(page.cardTintColor)
            ) {
                bmp?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = entry.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (entry.isUserPost) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = KidColors.Coral,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Của bé",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(entry.avatarBgHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = entry.avatarEmoji, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = entry.authorName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = KidColors.InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Heart reaction + count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLike)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Heart",
                        tint = if (isLiked) KidColors.Coral else KidColors.MutedInk,
                        modifier = Modifier
                            .size(18.dp)
                            .scale(heartScale)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$likesCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiked) KidColors.Coral else KidColors.MutedInk
                    )
                }
            }
        }
    }
}
