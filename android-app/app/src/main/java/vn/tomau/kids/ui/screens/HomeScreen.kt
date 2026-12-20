package vn.tomau.kids.ui.screens

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.tomau.kids.data.primary
import vn.tomau.kids.R
import vn.tomau.kids.data.AgeMode
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.AppSettings
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageCategory
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.primary
import vn.tomau.kids.data.secondary
import vn.tomau.kids.ui.theme.KidColors

@Composable
fun HomeScreen(
    settings: AppSettings,
    savedArtworks: List<SavedArtwork>,
    onSelectPage: (ColoringPage) -> Unit,
    onOpenFreeDraw: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenParentCorner: () -> Unit,
    onSelectAgeMode: (AgeMode) -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleSound: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(PageCategory.ALL) }
    val lang = settings.language
    val isToddler = settings.ageMode == AgeMode.TODDLER_2_4

    val filteredPages = remember(selectedCategory, settings.favoritePageIds) {
        when (selectedCategory) {
            PageCategory.ALL -> ColoringPagesRepository.pages
            PageCategory.FAVORITES -> ColoringPagesRepository.pages.filter {
                settings.favoritePageIds.contains(it.id)
            }
            else -> ColoringPagesRepository.pages.filter { it.category == selectedCategory }
        }
    }

    val latestByPageId = remember(savedArtworks) {
        savedArtworks.groupBy { it.pageId }.mapValues { (_, list) -> list.maxByOrNull { it.updatedAtMillis } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF4DC), KidColors.PaperCream, Color(0xFFFFFAF2))
                )
            )
    ) {
        // Clean airy brand bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "Bé Tập Tô",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .border(2.dp, Color(0xFFFFC95C), RoundedCornerShape(15.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.primary("Bé Tập Tô", "KidColor Studio"),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = lang.secondary("Bé Tập Tô", "KidColor Studio")
                if (sub != null) {
                    Text(
                        text = sub,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = KidColors.MutedInk,
                        maxLines = 1
                    )
                }
            }

            // Sound button
            TactileCircleIconButton(
                icon = if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                bg = if (settings.soundEnabled) KidColors.SoftMint else Color(0xFFECEFF1),
                tint = if (settings.soundEnabled) Color(0xFF0E8074) else KidColors.MutedInk,
                onClick = onToggleSound
            )
            Spacer(modifier = Modifier.width(8.dp))

            // Compact language pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KidColors.SoftYellow,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .height(42.dp)
                    .clickable(onClick = onCycleLanguage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = Color(0xFF9C5E00),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.VI -> "VI"
                            AppLanguage.EN -> "EN"
                            AppLanguage.BILINGUAL -> "VI·EN"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KidColors.InkSlate
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Parent Lock button
            TactileCircleIconButton(
                icon = Icons.Rounded.Lock,
                bg = KidColors.SoftLavender,
                tint = KidColors.Grape,
                onClick = onOpenParentCorner
            )
        }

        // Clean segmented Age Switcher (zero clipping)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF3E7D2),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(46.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AgeSegmentTab(
                    label = lang.primary("Bé Nhỏ · 2–4", "Toddlers · 2–4"),
                    selected = isToddler,
                    activeColor = KidColors.Coral,
                    onClick = { onSelectAgeMode(AgeMode.TODDLER_2_4) },
                    modifier = Modifier.weight(1f)
                )
                AgeSegmentTab(
                    label = lang.primary("Khám Phá · 5–8", "Explorers · 5–8"),
                    selected = !isToddler,
                    activeColor = KidColors.Sky,
                    onClick = { onSelectAgeMode(AgeMode.EXPLORER_5_8) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Three chunky 3D-lip Toy Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyActionButton(
                title = lang.primary("Vẽ tự do", "Free Draw"),
                subtitle = lang.secondary("Sáng tạo", "Free Draw") ?: lang.primary("Sáng tạo", "Create"),
                icon = Icons.Rounded.Brush,
                topColor = Color(0xFFF1E8FF),
                lipColor = Color(0xFFD1BFFF),
                iconBg = KidColors.Grape,
                onClick = onOpenFreeDraw,
                modifier = Modifier.weight(1f)
            )
            ToyActionButton(
                title = lang.primary("Pha màu", "Color Lab"),
                subtitle = lang.secondary("Học màu", "Mix Colors") ?: lang.primary("Học màu", "Mix"),
                icon = Icons.Rounded.Science,
                topColor = Color(0xFFFFF2CC),
                lipColor = Color(0xFFF2D074),
                iconBg = Color(0xFFE68A00),
                onClick = onOpenColorLab,
                modifier = Modifier.weight(1f)
            )
            ToyActionButton(
                title = lang.primary("Phòng tranh", "Gallery"),
                subtitle = "${savedArtworks.size} ${lang.primary("bức", "saved")}",
                icon = Icons.Rounded.Collections,
                topColor = Color(0xFFDFF7F4),
                lipColor = Color(0xFF9BE3DA),
                iconBg = Color(0xFF0E9487),
                onClick = onOpenGallery,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Category pills with playful icons (clean, never cut awkwardly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PageCategory.entries.forEach { cat ->
                val active = selectedCategory == cat
                val icon = when (cat) {
                    PageCategory.ALL -> Icons.Rounded.Apps
                    PageCategory.FAVORITES -> Icons.Rounded.Favorite
                    PageCategory.ANIMALS -> Icons.Rounded.Pets
                    PageCategory.VIETNAM -> Icons.Rounded.Star
                    PageCategory.NATURE -> Icons.Rounded.Park
                    PageCategory.LETTERS_NUMBERS -> Icons.Rounded.Abc
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) KidColors.InkSlate else Color.White,
                    shadowElevation = if (active) 3.dp else 1.dp,
                    modifier = Modifier
                        .height(40.dp)
                        .clickable { selectedCategory = cat }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) KidColors.Sunny else KidColors.MutedInk,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.primary(cat.labelVi, cat.labelEn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else KidColors.InkSlate
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vibrant Storybook Coloring Grid
        if (filteredPages.isEmpty() && selectedCategory == PageCategory.FAVORITES) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = KidColors.Coral,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = lang.primary(
                            "Bé chưa thả tim bức tranh nào!",
                            "No favorite pages yet!"
                        ),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KidColors.InkSlate,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lang.primary(
                            "Mở một bức tranh bất kỳ và chạm biểu tượng Trái tim ở góc trên nhé!",
                            "Open any page and tap the Heart at the top-right!"
                        ),
                        fontSize = 13.sp,
                        color = KidColors.MutedInk,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPages, key = { it.id }) { page ->
                    StorybookPageCard(
                        page = page,
                        savedArtwork = latestByPageId[page.id],
                        isFavorite = settings.favoritePageIds.contains(page.id),
                        language = lang,
                        onClick = { onSelectPage(page) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TactileCircleIconButton(
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bg,
        shadowElevation = 2.dp,
        modifier = Modifier.size(42.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun AgeSegmentTab(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeColor else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.ChildCare else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (selected) Color.White else KidColors.MutedInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else KidColors.MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToyActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    topColor: Color,
    lipColor: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(lipColor)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(topColor)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = KidColors.MutedInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StorybookPageCard(
    page: ColoringPage,
    savedArtwork: SavedArtwork?,
    isFavorite: Boolean,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val thumbBitmap = remember(savedArtwork?.thumbnailPath, savedArtwork?.updatedAtMillis) {
        savedArtwork?.thumbnailPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }

    // 3D storybook card with pastel frame & tactile bottom lip
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(page.accentColor.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(2.dp, page.cardTintColor, RoundedCornerShape(24.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(page.cardTintColor)
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = page.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (page.previewResId != 0) {
                    Image(
                        painter = painterResource(id = page.previewResId),
                        contentDescription = page.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isFavorite) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = KidColors.Coral,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (savedArtwork != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = KidColors.Leaf,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = language.primary("Đã tô", "Saved"),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = language.primary(page.titleVi, page.titleEn),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KidColors.InkSlate,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val secondary = language.secondary(page.titleVi, page.titleEn)
            if (secondary != null) {
                Text(
                    text = secondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = KidColors.MutedInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
