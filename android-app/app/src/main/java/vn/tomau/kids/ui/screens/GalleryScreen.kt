package vn.tomau.kids.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.SavedArtwork
import vn.tomau.kids.data.pick
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryScreen(
    language: AppLanguage,
    artworks: List<SavedArtwork>,
    onContinueArtwork: (SavedArtwork) -> Unit,
    onRequestShare: (SavedArtwork) -> Unit,
    onRequestExport: (SavedArtwork) -> Unit,
    onRequestPrint: (SavedArtwork) -> Unit,
    onRequestDelete: (SavedArtwork) -> Unit,
    onSpeakArtworkTitle: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    var showSlideshow by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KidColors.PaperCream)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = KidColors.CardWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = KidColors.InkSlate)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.primary("Phòng Tranh Của Bé", "My Art Gallery"),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = language.primary(
                        "Lưu an toàn trên thiết bị · Không tải lên mạng",
                        "Stored safely on device · Never uploaded"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (artworks.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KidColors.Grape,
                    shadowElevation = 3.dp,
                    modifier = Modifier.clickable { showSlideshow = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = language.primary("Chiếu tranh", "Slideshow"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (artworks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(KidColors.SoftYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = KidColors.Sunny,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = language.primary("Chưa có bức tranh nào", "No artwork yet"),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = language.primary(
                            "Hãy chọn một bức tranh và nhấn Lưu để trưng bày tại đây nhé!",
                            "Pick a page and tap Save to show your art here!"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 166.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(artworks, key = { it.id }) { art ->
                    val bmp by produceState<ImageBitmap?>(
                        initialValue = null,
                        art.thumbnailPath,
                        art.updatedAtMillis
                    ) {
                        value = withContext(Dispatchers.IO) {
                            runCatching { BitmapFactory.decodeFile(art.thumbnailPath)?.asImageBitmap() }.getOrNull()
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = KidColors.CardWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .clickable { onContinueArtwork(art) }
                            ) {
                                val loadedBmp = bmp
                                if (loadedBmp != null) {
                                    Image(
                                        bitmap = loadedBmp,
                                        contentDescription = art.titleVi,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = language.primary(art.titleVi, art.titleEn),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dateFmt.format(Date(art.updatedAtMillis)),
                                fontSize = 11.sp,
                                color = KidColors.MutedInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // Row 1: Primary clear Continue pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = KidColors.SoftLavender,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clickable { onContinueArtwork(art) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = KidColors.Grape,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = language.primary("Tô tiếp", "Continue"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KidColors.Grape,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Row 2: 4 equal circular action buttons (never squished on narrow screens)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GalleryActionCircle(
                                    icon = Icons.Rounded.Share,
                                    contentDescription = "Share",
                                    bgColor = Color(0xFFE5EEFF),
                                    tint = Color(0xFF2D6BFF),
                                    onClick = { onRequestShare(art) },
                                    modifier = Modifier.weight(1f)
                                )
                                GalleryActionCircle(
                                    icon = Icons.Rounded.Download,
                                    contentDescription = "Export PNG",
                                    bgColor = KidColors.SoftMint,
                                    tint = Color(0xFF0E8074),
                                    onClick = { onRequestExport(art) },
                                    modifier = Modifier.weight(1f)
                                )
                                GalleryActionCircle(
                                    icon = Icons.Rounded.Print,
                                    contentDescription = "Print",
                                    bgColor = KidColors.SoftYellow,
                                    tint = Color(0xFFBA7200),
                                    onClick = { onRequestPrint(art) },
                                    modifier = Modifier.weight(1f)
                                )
                                GalleryActionCircle(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    bgColor = Color(0xFFFFEBEE),
                                    tint = KidColors.Coral,
                                    onClick = { onRequestDelete(art) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSlideshow && artworks.isNotEmpty()) {
        GallerySlideshowDialog(
            artworks = artworks,
            language = language,
            dateFmt = dateFmt,
            onSpeakTitle = onSpeakArtworkTitle,
            onDismiss = { showSlideshow = false }
        )
    }
}

@Composable
private fun GallerySlideshowDialog(
    artworks: List<SavedArtwork>,
    language: AppLanguage,
    dateFmt: SimpleDateFormat,
    onSpeakTitle: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var index by remember(artworks) { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    val safeIdx = index.coerceIn(0, artworks.lastIndex)
    val current = artworks[safeIdx]

    LaunchedEffect(safeIdx) {
        onSpeakTitle(current.titleVi, current.titleEn)
    }

    LaunchedEffect(isPlaying, safeIdx, artworks.size) {
        if (isPlaying && artworks.size > 1) {
            delay(3600L)
            index = (safeIdx + 1) % artworks.size
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF01C2230))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${safeIdx + 1} / ${artworks.size}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (isPlaying) KidColors.Sunny else Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(onClick = { isPlaying = !isPlaying }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = if (isPlaying) KidColors.InkSlate else Color.White
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Crossfade(
                    targetState = current,
                    animationSpec = tween(420),
                    label = "gallery_slide",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) { slideArt ->
                    val bmp by produceState<ImageBitmap?>(
                        initialValue = null,
                        slideArt.thumbnailPath,
                        slideArt.updatedAtMillis
                    ) {
                        value = withContext(Dispatchers.IO) {
                            runCatching { BitmapFactory.decodeFile(slideArt.thumbnailPath)?.asImageBitmap() }.getOrNull()
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color.White,
                            shadowElevation = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .border(6.dp, Color(0xFFFFF4D1), RoundedCornerShape(28.dp))
                        ) {
                            val loaded = bmp
                            if (loaded != null) {
                                Image(
                                    bitmap = loaded,
                                    contentDescription = slideArt.titleVi,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            enabled = artworks.size > 1,
                            onClick = { index = (safeIdx - 1 + artworks.size) % artworks.size }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous",
                                tint = Color.White
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = language.pick(current.titleVi, current.titleEn),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateFmt.format(Date(current.updatedAtMillis)),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            enabled = artworks.size > 1,
                            onClick = { index = (safeIdx + 1) % artworks.size }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    bgColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            modifier = Modifier
                .size(32.dp)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
