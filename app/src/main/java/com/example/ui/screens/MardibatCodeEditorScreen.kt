package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlockCatalog
import com.example.model.BlockCategory
import com.example.model.BlockData
import com.example.model.BlockPreset
import com.example.model.BlockType
import com.example.model.SpriteData
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.BlockEventsAmber
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MardibatCodeEditorScreen(
    sprite: SpriteData,
    onBack: () -> Unit,
    onAddBlock: (BlockData) -> Unit,
    onUpdateBlock: (Int, BlockData) -> Unit,
    onMoveBlock: (Int, Int) -> Unit,
    onDeleteBlock: (Int) -> Unit,
    onOpenSpriteLookEditor: () -> Unit,
    onUpdateSpriteProperties: (SpriteData) -> Unit
) {
    BackHandler { onBack() }

    var selectedFilterCategory by remember { mutableStateOf<BlockCategory?>(null) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showBlockPalette by remember { mutableStateOf(false) }
    var editingBlockIndex by remember { mutableStateOf<Int?>(null) }
    var showPropertiesSheet by remember { mutableStateOf(false) }
    var fastBarVisible by remember { mutableStateOf(true) }

    val pillColor = selectedFilterCategory?.color ?: BlockEventsAmber
    val firstHatTitle = sprite.blocks.firstOrNull { it.blockType().isHatEvent }?.blockType()?.title
    val pillLabel = selectedFilterCategory?.title ?: firstHatTitle ?: "When Scene Starts"

    val filteredIndexedBlocks = remember(sprite.blocks, selectedFilterCategory) {
        sprite.blocks.mapIndexed { index, block -> index to block }
            .filter { (_, block) ->
                selectedFilterCategory == null || block.blockType().category == selectedFilterCategory
            }
    }

    val indents = remember(sprite.blocks) {
        var depth = 0
        sprite.blocks.map { blk ->
            val t = blk.blockType()
            if (t == BlockType.END_BLOCK) {
                depth = (depth - 1).coerceAtLeast(0)
                depth
            } else {
                val cur = depth
                if (t == BlockType.REPEAT_TIMES || t == BlockType.FOREVER_START) depth++
                cur
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("mardibat_code_editor_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Row matching reference screenshot: [Amber/Category Pill with triangle ▷]  [-> Back to]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = pillColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { showCategorySheet = true }
                        .testTag("mardibat_category_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        // Outlined right-pointing triangle matching reference "Block Category" indicator
                        Canvas(modifier = Modifier.size(26.dp)) {
                            val p = Path().apply {
                                moveTo(size.width * 0.22f, size.height * 0.14f)
                                lineTo(size.width * 0.86f, size.height * 0.50f)
                                lineTo(size.width * 0.22f, size.height * 0.86f)
                                close()
                            }
                            drawPath(
                                path = p,
                                color = Color(0xFF1A1229),
                                style = Stroke(width = 3.2f, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                // Top-right "Back to" arrow matching screenshot
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("mardibat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Back to stage",
                        tint = DeepPlumDark.copy(alpha = 0.9f).let { Color(0xFF150E24) },
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Back\nto",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 12.sp
                        ),
                        color = Color.White
                    )
                }
            }

            // Sprite label + .mardibat script badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${sprite.name} • .mardibat",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextLavender,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${filteredIndexedBlocks.size} / ${sprite.blocks.size} блоков",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyan
                )
            }

            // Block list area
            if (filteredIndexedBlocks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (selectedFilterCategory == null) "Скрипт .mardibat пока пуст" else "Нет блоков в категории «${selectedFilterCategory?.title}»",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Нажмите + справа внизу, чтобы выбрать из ${BlockCatalog.allPresets.size}+ блоков, Джойстика или Кнопок",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextLavender
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(
                        items = filteredIndexedBlocks,
                        key = { (idx, blk) -> "${blk.id}_$idx" }
                    ) { (originalIndex, block) ->
                        val bType = block.blockType()
                        val indentDp = (indents.getOrElse(originalIndex) { 0 } * 18).dp
                        val isHat = bType.isHatEvent
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = if (isHat) 24.dp else 16.dp,
                                topEnd = if (isHat) 24.dp else 16.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp
                            ),
                            color = bType.category.color,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = indentDp,
                                    top = if (isHat && originalIndex > 0) 8.dp else 0.dp
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { editingBlockIndex = originalIndex }
                                .testTag("block_item_$originalIndex")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bType.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    val summary = formatMardibatBlockParams(block)
                                    if (summary.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                                IconButton(onClick = { onMoveBlock(originalIndex, -1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveBlock(originalIndex, 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteBlock(originalIndex) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete block", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Dock matching reference photo: [FastBar: X | Brush | Sliders] + [Scalloped Lavender '+']
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (fastBarVisible) {
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = Color(0xFFB79CF2),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .testTag("mardibat_fast_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { fastBarVisible = false },
                            modifier = Modifier.testTag("fastbar_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close fast bar",
                                tint = DeepPlumDark,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSpriteLookEditor,
                            modifier = Modifier.testTag("fastbar_look_editor_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = "Sprite look editor",
                                tint = DeepPlumDark,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(
                            onClick = { showPropertiesSheet = true },
                            modifier = Modifier.testTag("fastbar_properties_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Sprite properties",
                                tint = DeepPlumDark,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFB79CF2),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { fastBarVisible = true }
                        .testTag("fastbar_reopen_button")
                ) {
                    Text(
                        text = "FastBar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = DeepPlumDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            ScallopedAddButton(
                contentDescription = "Add new block",
                testTag = "mardibat_add_block_button",
                onClick = { showBlockPalette = true }
            )
        }
    }

    if (showCategorySheet) {
        CategoryFilterSheet(
            selected = selectedFilterCategory,
            onDismiss = { showCategorySheet = false },
            onSelect = { cat ->
                selectedFilterCategory = cat
                showCategorySheet = false
            }
        )
    }

    if (showBlockPalette) {
        BlockPaletteSheet(
            initialCategory = selectedFilterCategory ?: BlockCategory.MOTION,
            onDismiss = { showBlockPalette = false },
            onAddPreset = { preset ->
                showBlockPalette = false
                onAddBlock(preset.toBlockData())
            }
        )
    }

    val editIdx = editingBlockIndex
    if (editIdx != null && editIdx in sprite.blocks.indices) {
        EditBlockSheet(
            block = sprite.blocks[editIdx],
            onDismiss = { editingBlockIndex = null },
            onSave = { updated ->
                editingBlockIndex = null
                onUpdateBlock(editIdx, updated)
            }
        )
    }

    if (showPropertiesSheet) {
        SpritePropertiesSheet(
            sprite = sprite,
            onDismiss = { showPropertiesSheet = false },
            onSave = { updated ->
                showPropertiesSheet = false
                onUpdateSpriteProperties(updated)
            }
        )
    }
}

@Composable
fun ScallopedAddButton(
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(82.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = minOf(cx, cy) * 0.94f
            val lobes = 10
            val steps = 120
            val shadowPath = Path()
            val blobPath = Path()
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps) * (2.0 * PI)
                val r = baseR * (0.90 + 0.10 * cos(lobes * theta))
                val px = cx + (r * cos(theta)).toFloat()
                val py = cy + (r * sin(theta)).toFloat()
                if (i == 0) {
                    blobPath.moveTo(px, py)
                    shadowPath.moveTo(px, py + 5f)
                } else {
                    blobPath.lineTo(px, py)
                    shadowPath.lineTo(px, py + 5f)
                }
            }
            blobPath.close()
            shadowPath.close()
            drawPath(shadowPath, Color.Black.copy(alpha = 0.28f))
            drawPath(blobPath, Color(0xFFB59AF5))
        }
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = contentDescription,
            tint = DeepPlumDark,
            modifier = Modifier.size(44.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterSheet(
    selected: BlockCategory?,
    onDismiss: () -> Unit,
    onSelect: (BlockCategory?) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Категории блоков (.mardibat)", style = MaterialTheme.typography.titleLarge, color = TextWhite)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected == null) BlockEventsAmber else SurfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(null) }
                    .testTag("filter_cat_all")
            ) {
                Text(
                    text = "Все блоки скрипта",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            LazyColumn(
                modifier = Modifier.heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BlockCategory.entries, key = { it.name }) { cat ->
                    val isSelected = cat == selected
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) cat.color else SurfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = cat.color,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(cat) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cat.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "${BlockCatalog.presetsFor(cat).size} бл.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextLavender
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockPaletteSheet(
    initialCategory: BlockCategory = BlockCategory.MOTION,
    onDismiss: () -> Unit,
    onAddPreset: (BlockPreset) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }

    val displayedPresets = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            BlockCatalog.presetsFor(selectedCategory)
        } else {
            BlockCatalog.allPresets.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true) ||
                    it.category.title.contains(q, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 620.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Блоки (${BlockCatalog.allPresets.size}+)", style = MaterialTheme.typography.headlineSmall, color = TextWhite)
                Text(
                    text = "${BlockCategory.entries.size} вкладок",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentCyan
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск среди ${BlockCatalog.allPresets.size} блоков...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentCyan) },
                trailingIcon = {
                    AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextLavender)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("palette_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlockCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory && searchQuery.isBlank()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cat.color else SurfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                searchQuery = ""
                                selectedCategory = cat
                            }
                            .testTag("palette_tab_${cat.name}")
                    ) {
                        Text(
                            text = "${cat.title} (${BlockCatalog.presetsFor(cat).size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(displayedPresets, key = { it.id }) { preset ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = preset.category.color,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onAddPreset(preset) }
                            .testTag("palette_preset_${preset.id}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            if (preset.subtitle.isNotBlank()) {
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBlockSheet(
    block: BlockData,
    onDismiss: () -> Unit,
    onSave: (BlockData) -> Unit
) {
    val bType = block.blockType()
    var num1Str by remember(block.id) { mutableStateOf(block.num1.toString().removeSuffix(".0")) }
    var num2Str by remember(block.id) { mutableStateOf(block.num2.toString().removeSuffix(".0")) }
    var textStr by remember(block.id) { mutableStateOf(block.textValue) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(bType.title, style = MaterialTheme.typography.headlineMedium, color = TextWhite)

            if (!bType.hasNum1 && !bType.hasNum2 && !bType.hasText) {
                Text(
                    text = "У этого блока нет настраиваемых параметров.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender
                )
            }

            if (bType.hasNum1) {
                OutlinedTextField(
                    value = num1Str,
                    onValueChange = { num1Str = it },
                    label = { Text(bType.num1Label) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = OutlinePurple,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (bType.hasNum2) {
                OutlinedTextField(
                    value = num2Str,
                    onValueChange = { num2Str = it },
                    label = { Text(bType.num2Label) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = OutlinePurple,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (bType.hasText) {
                OutlinedTextField(
                    value = textStr,
                    onValueChange = { if (it.length <= 40) textStr = it },
                    label = { Text(bType.textLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = OutlinePurple,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    val n1 = num1Str.toDoubleOrNull() ?: block.num1
                    val n2 = num2Str.toDoubleOrNull() ?: block.num2
                    onSave(block.copy(num1 = n1, num2 = n2, textValue = textStr))
                },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Сохранить блок", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpritePropertiesSheet(
    sprite: SpriteData,
    onDismiss: () -> Unit,
    onSave: (SpriteData) -> Unit
) {
    var xVal by remember(sprite.id) { mutableFloatStateOf(sprite.x.toFloat()) }
    var yVal by remember(sprite.id) { mutableFloatStateOf(sprite.y.toFloat()) }
    var sizeVal by remember(sprite.id) { mutableFloatStateOf(sprite.sizePercent.toFloat()) }
    var rotVal by remember(sprite.id) { mutableFloatStateOf(sprite.rotationDeg.toFloat()) }
    var visible by remember(sprite.id) { mutableStateOf(sprite.visible) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Свойства: ${sprite.name}", style = MaterialTheme.typography.headlineSmall, color = TextWhite)

            Text("X: ${xVal.roundToInt()}   •   Y: ${yVal.roundToInt()}", color = AccentCyan, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = xVal,
                onValueChange = { xVal = it },
                valueRange = -95f..95f,
                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
            )
            Slider(
                value = yVal,
                onValueChange = { yVal = it },
                valueRange = -95f..95f,
                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
            )

            Text("Размер: ${sizeVal.roundToInt()}%   •   Поворот: ${rotVal.roundToInt()}°", color = TextLavender, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = sizeVal,
                onValueChange = { sizeVal = it },
                valueRange = 35f..240f,
                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
            )
            Slider(
                value = rotVal,
                onValueChange = { rotVal = it },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Видимость на сцене", color = TextWhite, style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = visible,
                    onCheckedChange = { visible = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = AccentCyan, checkedTrackColor = CardPurple)
                )
            }

            Button(
                onClick = {
                    onSave(
                        sprite.copy(
                            x = xVal.roundToInt().toDouble(),
                            y = yVal.roundToInt().toDouble(),
                            sizePercent = sizeVal.roundToInt().toLong(),
                            rotationDeg = rotVal.roundToInt().toDouble(),
                            visible = visible
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Применить свойства", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private fun formatMardibatBlockParams(block: BlockData): String {
    val t = block.blockType()
    val parts = mutableListOf<String>()
    if (t.hasNum1) {
        parts.add("${t.num1Label}: ${block.num1.toString().removeSuffix(".0")}")
    }
    if (t.hasNum2) {
        parts.add("${t.num2Label}: ${block.num2.toString().removeSuffix(".0")}")
    }
    if (t.hasText) {
        parts.add("\"${block.textValue}\"")
    }
    return parts.joinToString("  •  ")
}
