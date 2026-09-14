import re

def main():
    file_path = "app/src/main/java/com/example/MainActivity.kt"
    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    # 1. Update FrostedGlassTheme isGradient = false
    content = content.replace(
        """val FrostedGlassTheme = NexoTheme(
    id = "frosted_glass",
    name = "Frosted Glassmorphism",
    isGradient = true,""",
        """val FrostedGlassTheme = NexoTheme(
    id = "frosted_glass",
    name = "Frosted Glassmorphism",
    isGradient = false,"""
    )

    # 2. Update Favorites top bar to be an elevated floating glass surface with shadow
    old_fav_topbar = """                        topBar = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassCircleButton(
                                    icon = Icons.Default.ChevronLeft,
                                    contentDescription = "Back",
                                    onClick = { viewModel.showFavoritesPage = false },
                                    glassColor = if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.75f),
                                    borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.90f),
                                    tint = textColor,
                                    size = 40.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "Favorites",
                                    color = if (theme.isGradient) Color.White else textColor,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }"""

    new_fav_topbar = """                        topBar = {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x22000000),
                                        spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                                    ),
                                shape = RoundedCornerShape(26.dp),
                                color = if (viewModel.isDarkMode) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassCircleButton(
                                        icon = Icons.Default.ChevronLeft,
                                        contentDescription = "Back",
                                        onClick = { viewModel.showFavoritesPage = false },
                                        glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8),
                                        borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                                        tint = textColor,
                                        size = 40.dp,
                                        iconSize = 22.dp,
                                        shadowElevation = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Favorites",
                                        color = textColor,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }"""

    if old_fav_topbar in content:
        content = content.replace(old_fav_topbar, new_fav_topbar)
    else:
        print("WARN: old_fav_topbar not found")

    # 3. Update Moods screen header bar
    old_moods_header = """                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassCircleButton(
                                        icon = Icons.Default.ChevronLeft,
                                        contentDescription = "Back",
                                        onClick = { viewModel.selectedTab = 0 },
                                        glassColor = if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.75f),
                                        borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.90f),
                                        tint = textColor,
                                        size = 40.dp,
                                        iconSize = 24.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Moods",
                                        color = if (theme.isGradient) Color.White else textColor,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }"""

    new_moods_header = """                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x22000000),
                                            spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                                        ),
                                    shape = RoundedCornerShape(26.dp),
                                    color = if (viewModel.isDarkMode) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlassCircleButton(
                                            icon = Icons.Default.ChevronLeft,
                                            contentDescription = "Back",
                                            onClick = { viewModel.selectedTab = 0 },
                                            glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8),
                                            borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                                            tint = textColor,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            "Moods",
                                            color = textColor,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }"""

    if old_moods_header in content:
        content = content.replace(old_moods_header, new_moods_header)
    else:
        print("WARN: old_moods_header not found")

    # 4. Update Main Screen Top Bar and Segmented Tabs
    old_top_and_tabs = """                                // Top Bar with Frosted Glass Buttons (IMG_1189)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val topBtnBg = if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.80f)
                                    val topBtnBorder = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f)

                                    GlassCircleButton(
                                        icon = if (viewModel.allSongs.any { it.isFavorite }) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorites",
                                        onClick = { viewModel.showFavoritesPage = true },
                                        tint = if (viewModel.allSongs.any { it.isFavorite }) Color(0xFFFF2D55) else textColor,
                                        glassColor = topBtnBg,
                                        borderColor = topBtnBorder,
                                        size = 42.dp,
                                        iconSize = 22.dp
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // Centered translucent frosted pill search bar
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (viewModel.isDarkMode) Color(0xFF1F222D).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.80f))
                                            .border(1.dp, topBtnBorder, RoundedCornerShape(22.dp))
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                contentDescription = "Search",
                                                tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF8E8E93),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            BasicTextField(
                                                value = viewModel.searchQuery,
                                                onValueChange = { viewModel.searchQuery = it },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                textStyle = TextStyle(
                                                    color = textColor,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                decorationBox = { innerTextField ->
                                                    if (viewModel.searchQuery.isEmpty()) {
                                                        Text(
                                                            "Search Nexo...",
                                                            color = if (viewModel.isDarkMode) Color(0xFF8E92A2) else Color(0xFF8E8E93),
                                                            fontSize = 15.sp
                                                        )
                                                    }
                                                    innerTextField()
                                                }
                                            )
                                            if (viewModel.searchQuery.isNotEmpty()) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear",
                                                    tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF8E8E93),
                                                    modifier = Modifier.size(18.dp).clickable { viewModel.searchQuery = "" }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    GlassCircleButton(
                                        icon = Icons.Default.Equalizer,
                                        contentDescription = "Equalizer",
                                        onClick = { showEqualizer = true },
                                        tint = textColor,
                                        glassColor = topBtnBg,
                                        borderColor = topBtnBorder,
                                        size = 42.dp,
                                        iconSize = 22.dp
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    GlassCircleButton(
                                        icon = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        onClick = { showGlobalSettings = true },
                                        tint = textColor,
                                        glassColor = topBtnBg,
                                        borderColor = topBtnBorder,
                                        size = 42.dp,
                                        iconSize = 22.dp
                                    )
                                }

                                // Tabs: Library, Moods, Convert
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    listOf("Library", "Moods", "Convert").forEachIndexed { index, title ->
                                        val isSelected = viewModel.selectedTab == index
                                        val tabColor = if (theme.isGradient) {
                                            if (isSelected) Color.White else Color.White.copy(alpha = 0.70f)
                                        } else {
                                            if (isSelected) viewModel.primaryColor else TextGrey
                                        }
                                        val indicatorColor = if (theme.isGradient) {
                                            if (isSelected) Color.White else Color.Transparent
                                        } else {
                                            if (isSelected) viewModel.primaryColor else Color.Transparent
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clickable { viewModel.setTab(index) }
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                color = tabColor,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                fontSize = 16.sp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(56.dp)
                                                    .height(3.dp)
                                                    .background(
                                                        color = indicatorColor,
                                                        shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                                    )
                                            )
                                        }
                                    }
                                }

                                if (!theme.isGradient) {
                                    HorizontalDivider(color = dividerColor, thickness = 1.dp)
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }"""

    new_top_and_tabs = """                                // Top Bar with Frosted Glass Container & Drop Shadow (User: "top bar shadow add karo")
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x22000000),
                                            spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                                        ),
                                    shape = RoundedCornerShape(26.dp),
                                    color = if (viewModel.isDarkMode) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val topBtnBg = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8)
                                        val topBtnBorder = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White

                                        GlassCircleButton(
                                            icon = if (viewModel.allSongs.any { it.isFavorite }) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorites",
                                            onClick = { viewModel.showFavoritesPage = true },
                                            tint = if (viewModel.allSongs.any { it.isFavorite }) Color(0xFFFF2D55) else textColor,
                                            glassColor = topBtnBg,
                                            borderColor = topBtnBorder,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 2.dp
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Centered translucent frosted pill search bar with drop shadow
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .shadow(
                                                    elevation = 2.dp,
                                                    shape = RoundedCornerShape(21.dp),
                                                    ambientColor = Color(0x15000000),
                                                    spotColor = Color(0x20000000)
                                                )
                                                .clip(RoundedCornerShape(21.dp))
                                                .background(if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.85f) else Color(0xFFF3F4F8))
                                                .border(1.dp, topBtnBorder, RoundedCornerShape(21.dp))
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    Icons.Default.Search,
                                                    contentDescription = "Search",
                                                    tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                BasicTextField(
                                                    value = viewModel.searchQuery,
                                                    onValueChange = { viewModel.searchQuery = it },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                    textStyle = TextStyle(
                                                        color = textColor,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    decorationBox = { innerTextField ->
                                                        if (viewModel.searchQuery.isEmpty()) {
                                                            Text(
                                                                "Search Nexo...",
                                                                color = if (viewModel.isDarkMode) Color(0xFF8E92A2) else Color(0xFF8E8E93),
                                                                fontSize = 14.sp
                                                            )
                                                        }
                                                        innerTextField()
                                                    }
                                                )
                                                if (viewModel.searchQuery.isNotEmpty()) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Clear",
                                                        tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                                                        modifier = Modifier.size(18.dp).clickable { viewModel.searchQuery = "" }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        GlassCircleButton(
                                            icon = Icons.Default.Equalizer,
                                            contentDescription = "Equalizer",
                                            onClick = { showEqualizer = true },
                                            tint = textColor,
                                            glassColor = topBtnBg,
                                            borderColor = topBtnBorder,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 2.dp
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        GlassCircleButton(
                                            icon = Icons.Default.Settings,
                                            contentDescription = "Settings",
                                            onClick = { showGlobalSettings = true },
                                            tint = textColor,
                                            glassColor = topBtnBg,
                                            borderColor = topBtnBorder,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 2.dp
                                        )
                                    }
                                }

                                // Segmented Frosted Glass Tabs with Drop Shadow
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (viewModel.isDarkMode) Color(0xFF1C1E29).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.95f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .shadow(
                                                elevation = 4.dp,
                                                shape = RoundedCornerShape(16.dp),
                                                ambientColor = Color(0x18000000),
                                                spotColor = Color(0x25000000)
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf("Library", "Moods", "Convert").forEachIndexed { index, title ->
                                                val isSelected = viewModel.selectedTab == index
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(38.dp)
                                                        .then(
                                                            if (isSelected) {
                                                                Modifier
                                                                    .shadow(
                                                                        elevation = 3.dp,
                                                                        shape = RoundedCornerShape(12.dp),
                                                                        ambientColor = Color(0x25000000),
                                                                        spotColor = Color(0x35000000)
                                                                    )
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .background(if (viewModel.isDarkMode) viewModel.primaryColor.copy(alpha = 0.35f) else Color.White)
                                                                    .border(
                                                                        1.dp,
                                                                        if (viewModel.isDarkMode) Color.White.copy(alpha = 0.25f) else Color.White,
                                                                        RoundedCornerShape(12.dp)
                                                                    )
                                                            } else {
                                                                Modifier
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .clickable { viewModel.setTab(index) }
                                                            }
                                                        )
                                                        .clickable { viewModel.setTab(index) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = title,
                                                        color = if (isSelected) {
                                                            if (viewModel.isDarkMode) Color.White else viewModel.primaryColor
                                                        } else {
                                                            if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70)
                                                        },
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }"""

    if old_top_and_tabs in content:
        content = content.replace(old_top_and_tabs, new_top_and_tabs)
    else:
        print("WARN: old_top_and_tabs not found")

    # 5. Update LibraryView (Pinned top row + empty state card)
    old_library_view = """@Composable
fun LibraryView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addMusicLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    requestSync: () -> Unit
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "sync")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing)),
        label = "rotation"
    )

    var displayedSongs = viewModel.allSongs
    if (viewModel.searchQuery.isNotEmpty()) {
        displayedSongs = displayedSongs.filter { it.title.contains(viewModel.searchQuery, true) }
    }

    if (viewModel.allSongs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Sync,
                    contentDescription = null,
                    tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                    modifier = Modifier.size(64.dp).rotate(if (viewModel.isSyncing) rotation else 0f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.autoSync(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    Text("Sync Music Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pinned top row: Center "+ Add Music" and Right "Sync" button (IMG_1189)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Add Music button placed in center (IMG_1189)
                GlassPillButton(
                    text = "+ Add Music",
                    icon = Icons.Default.Add,
                    onClick = { addMusicLauncher.launch("audio/*") },
                    textColor = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                    glassColor = if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.85f),
                    borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.align(Alignment.Center)
                )

                // Sync button pinned at far right (IMG_1189)
                GlassCircleButton(
                    icon = Icons.Default.Sync,
                    contentDescription = "Sync",
                    onClick = requestSync,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .rotate(if (viewModel.isSyncing) rotation else 0f),
                    size = 42.dp,
                    iconSize = 22.dp,
                    tint = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                    glassColor = if (viewModel.isDarkMode) Color(0xFF242735).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.85f),
                    borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.95f)
                )
            }

            // Songs scroll smoothly beneath sticky buttons
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SongList(viewModel, displayedSongs, surfaceColor, textColor)
            }
        }
    }
}"""

    new_library_view = """@Composable
fun LibraryView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addMusicLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    requestSync: () -> Unit
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "sync")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing)),
        label = "rotation"
    )

    var displayedSongs = viewModel.allSongs
    if (viewModel.searchQuery.isNotEmpty()) {
        displayedSongs = displayedSongs.filter { it.title.contains(viewModel.searchQuery, true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned top row: Center "+ Add Music" and Right "Sync" button (IMG_1189) with drop shadows
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Add Music button placed in center (IMG_1189)
            GlassPillButton(
                text = "+ Add Music",
                icon = Icons.Default.Add,
                onClick = { addMusicLauncher.launch("audio/*") },
                textColor = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.align(Alignment.Center)
            )

            // Sync button pinned at far right (IMG_1189)
            GlassCircleButton(
                icon = Icons.Default.Sync,
                contentDescription = "Sync",
                onClick = requestSync,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .rotate(if (viewModel.isSyncing) rotation else 0f),
                size = 40.dp,
                iconSize = 22.dp,
                tint = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                shadowElevation = 3.dp
            )
        }

        if (viewModel.allSongs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x20000000),
                            spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = if (viewModel.isDarkMode) Color(0xFF1E202B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(viewModel.primaryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Sync,
                                contentDescription = null,
                                tint = viewModel.primaryColor,
                                modifier = Modifier
                                    .size(34.dp)
                                    .rotate(if (viewModel.isSyncing) rotation else 0f)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Your Library is Empty",
                            color = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Sync your local music files or manually pick audio to start listening.",
                            color = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.autoSync(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp)),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Music Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        } else {
            // Songs scroll smoothly beneath sticky buttons
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SongList(viewModel, displayedSongs, surfaceColor, textColor)
            }
        }
    }
}"""

    if old_library_view in content:
        content = content.replace(old_library_view, new_library_view)
    else:
        print("WARN: old_library_view not found")

    # 6. SongList items card drop shadow
    old_song_row = """                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .background(cardBg, cardShape)
                        .border(1.2.dp, cardBorderColor, cardShape)"""

    new_song_row = """                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .shadow(
                            elevation = if (isSelected) 4.dp else 2.dp,
                            shape = cardShape,
                            ambientColor = if (isDark) Color.Black else Color(0x18000000),
                            spotColor = if (isDark) Color.Black else Color(0x25000000)
                        )
                        .background(cardBg, cardShape)
                        .border(1.2.dp, cardBorderColor, cardShape)"""

    if old_song_row in content:
        content = content.replace(old_song_row, new_song_row)
    else:
        print("WARN: old_song_row not found")

    # 7. ConvertView card
    old_convert_view = """@Composable
fun ConvertView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addVideoLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.VideoLibrary,
            contentDescription = null,
            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Convert Video to Audio",
            color = if (theme.isGradient) Color.White else textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Select any video file from your phone to convert and play as audio.",
            color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { addVideoLauncher.launch("video/*") },
            colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
            shape = RoundedCornerShape(32.dp),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp)
        ) {
            Text("Select Video", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}"""

    new_convert_view = """@Composable
fun ConvertView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addVideoLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    val isDark = viewModel.isDarkMode
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = if (isDark) Color.Black else Color(0x20000000),
                    spotColor = if (isDark) Color.Black else Color(0x30000000)
                ),
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xFF1E202B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(viewModel.primaryColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = viewModel.primaryColor,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Video to Audio Converter",
                    color = if (isDark) Color.White else Color(0xFF1C1C1E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Select any video from your device. It will automatically convert and play in your music library as an audio track.",
                    color = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { addVideoLauncher.launch("video/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp)),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Video File", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}"""

    if old_convert_view in content:
        content = content.replace(old_convert_view, new_convert_view)
    else:
        print("WARN: old_convert_view not found")

    # 8. BottomPlayer (Flow Bar & Circle Baar)
    old_circle_baar = """                // CIRCLE BAAR: Rotating disc / icon, text is completely removed, taps open Full Screen Player
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (theme.isGradient) {
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))
                                )
                            } else {
                                Brush.radialGradient(
                                    listOf(viewModel.primaryColor.copy(alpha = 0.15f), Color.White)
                                )
                            }
                        )
                        .border(
                            1.5.dp,
                            if (theme.isGradient) Color.White.copy(alpha = 0.75f) else viewModel.primaryColor.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .rotate(rotatingAngle)
                        .clickable { viewModel.showFullScreenPlayer = true },
                    contentAlignment = Alignment.Center
                )"""

    new_circle_baar = """                // CIRCLE BAAR: Rotating disc / icon with shadow, taps open Full Screen Player
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x30000000),
                            spotColor = Color(0x40000000)
                        )
                        .clip(CircleShape)
                        .background(
                            if (viewModel.isDarkMode) {
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))
                                )
                            } else {
                                Brush.radialGradient(
                                    listOf(viewModel.primaryColor.copy(alpha = 0.20f), Color.White)
                                )
                            }
                        )
                        .border(
                            1.5.dp,
                            if (viewModel.isDarkMode) Color.White.copy(alpha = 0.75f) else viewModel.primaryColor.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .rotate(rotatingAngle)
                        .clickable { viewModel.showFullScreenPlayer = true },
                    contentAlignment = Alignment.Center
                )"""

    if old_circle_baar in content:
        content = content.replace(old_circle_baar, new_circle_baar)
    else:
        print("WARN: old_circle_baar not found")

    old_flow_baar = """        // FLOW BAAR: "Sabse pehle flow baar ko halka sa niche karo"
        val playerBrush = theme.playerBrush
        val playerBg = if (theme.isGradient) theme.playerBackground else (if (viewModel.isDarkMode) SurfaceDarker else Color.White)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = if (playerBrush != null) Color.Transparent else playerBg,
            shadowElevation = if (theme.isGradient) 0.dp else 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (playerBrush != null) Modifier.background(playerBrush)
                        else Modifier.background(playerBg)
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Progress Slider & Timers
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatTime(currentPosition),
                            color = if (theme.isGradient) Color.White.copy(alpha = 0.85f) else textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = currentPosition.toFloat(),
                            onValueChange = { AudioController.seekTo(it.toInt()) },
                            valueRange = 0f..max(1f, duration.toFloat()),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.35f) else Color(0xFFE0E0E0)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            formatTime(duration),
                            color = if (theme.isGradient) Color.White.copy(alpha = 0.85f) else textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Playback Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, if (theme.isGradient) Color.White.copy(alpha = 0.6f) else TextGrey),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                repeatMode.name,
                                color = if (theme.isGradient) Color.White else TextGrey,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = { AudioController.playPrevious() }) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (theme.isGradient) {
                                        Brush.radialGradient(
                                            listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.20f))
                                        )
                                    } else {
                                        Brush.radialGradient(
                                            listOf(viewModel.primaryColor, viewModel.primaryColor)
                                        )
                                    }
                                )
                                .border(1.5.dp, if (theme.isGradient) Color.White.copy(alpha = 0.75f) else Color.Transparent, CircleShape)
                                .clickable { AudioController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(onClick = { AudioController.playNext() }) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(onClick = { showSpeedSettings = true }) {
                            Icon(
                                Icons.Default.Apps,
                                contentDescription = "Speed",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Volume Controls
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = if (theme.isGradient) Color.White.copy(alpha = 0.65f) else Color(0xFFA0B2C6),
                            modifier = Modifier.size(18.dp).clickable { showVolumeSettings = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Volume Down",
                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            modifier = Modifier.size(18.dp).clickable {
                                AudioController.updateVolume(max(0f, volume - viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = volume,
                            onValueChange = { AudioController.updateVolume(it); viewModel.savePrefs() },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.35f) else Color(0xFFE0E0E0)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Volume Up",
                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            modifier = Modifier.size(18.dp).clickable {
                                AudioController.updateVolume(min(1f, volume + viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "${(volume * 100).toInt()}%",
                            color = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }"""

    new_flow_baar = """        // FLOW BAAR: Elevated with prominent shadow (User: "Flow bar and top bar shadow add karo")
        val isDark = viewModel.isDarkMode
        val playerBg = if (isDark) Color(0xFF1B1D27).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.94f)
        val playerBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.95f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    ambientColor = if (isDark) Color.Black else Color(0x35000000),
                    spotColor = if (isDark) Color.Black else Color(0x45000000)
                ),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = playerBg,
            border = BorderStroke(1.dp, playerBorder),
            shadowElevation = 16.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(playerBg)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Progress Slider & Timers with high contrast
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatTime(currentPosition),
                            color = if (isDark) Color(0xFFD1D5DB) else Color(0xFF4B5563),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = currentPosition.toFloat(),
                            onValueChange = { AudioController.seekTo(it.toInt()) },
                            valueRange = 0f..max(1f, duration.toFloat()),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = viewModel.primaryColor,
                                activeTrackColor = viewModel.primaryColor,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB)
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            formatTime(duration),
                            color = if (isDark) Color(0xFFD1D5DB) else Color(0xFF4B5563),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Playback Buttons with shadows and high contrast
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            border = BorderStroke(1.2.dp, if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) Color(0xFF262938).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f)
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .shadow(2.dp, RoundedCornerShape(50))
                        ) {
                            Text(
                                repeatMode.name,
                                color = if (isDark) Color.White else Color(0xFF1C1C1E),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = { AudioController.playPrevious() }) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0x35000000),
                                    spotColor = Color(0x45000000)
                                )
                                .clip(CircleShape)
                                .background(viewModel.primaryColor)
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .clickable { AudioController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(onClick = { AudioController.playNext() }) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(onClick = { showSpeedSettings = true }) {
                            Icon(
                                Icons.Default.Apps,
                                contentDescription = "Speed",
                                tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Volume Controls with high contrast and smooth slider
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70),
                            modifier = Modifier.size(20.dp).clickable { showVolumeSettings = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Volume Down",
                            tint = viewModel.primaryColor,
                            modifier = Modifier.size(20.dp).clickable {
                                AudioController.updateVolume(max(0f, volume - viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = volume,
                            onValueChange = { AudioController.updateVolume(it); viewModel.savePrefs() },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = viewModel.primaryColor,
                                activeTrackColor = viewModel.primaryColor,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Volume Up",
                            tint = viewModel.primaryColor,
                            modifier = Modifier.size(20.dp).clickable {
                                AudioController.updateVolume(min(1f, volume + viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "${(volume * 100).toInt()}%",
                            color = if (isDark) Color.White else Color(0xFF1C1C1E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }"""

    if old_flow_baar in content:
        content = content.replace(old_flow_baar, new_flow_baar)
    else:
        print("WARN: old_flow_baar not found")

    # 9. Update EqualizerView text and slider colors
    old_eq_view = """fun EqualizerView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    onClose: (() -> Unit)? = null
) {
    val bands = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val defaultLevels = listOf(0.2f, 0.5f, 0.4f, 0.7f, 0.6f)
    var levels by remember { mutableStateOf(defaultLevels) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Equalizer",
                color = if (theme.isGradient) Color.White else textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = if (theme.isGradient) Color.White else textColor
                    )
                }
            }
        }
        Text(
            "Adjust frequencies for the perfect sound",
            color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth().height(250.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bands.forEachIndexed { index, bandName ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "${(levels[index] * 100).toInt()}%",
                        color = if (theme.isGradient) Color.White.copy(alpha = 0.9f) else textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .width(40.dp)
                    ) {
                        Slider(
                            value = levels[index],
                            onValueChange = { newValue ->
                                val newLevels = levels.toMutableList()
                                newLevels[index] = newValue
                                levels = newLevels
                            },
                            modifier = Modifier
                                .graphicsLayer {
                                    rotationZ = -90f
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                }
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        androidx.compose.ui.unit.Constraints(
                                            minWidth = constraints.minHeight,
                                            maxWidth = constraints.maxHeight,
                                            minHeight = constraints.minWidth,
                                            maxHeight = constraints.maxWidth,
                                        )
                                    )
                                    layout(placeable.height, placeable.width) {
                                        placeable.place(-placeable.width, 0)
                                    }
                                },
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.8f) else viewModel.primaryColor.copy(alpha = 0.8f),
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.3f) else TextGrey.copy(alpha = 0.3f)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        bandName,
                        color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}"""

    new_eq_view = """fun EqualizerView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    onClose: (() -> Unit)? = null
) {
    val bands = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val defaultLevels = listOf(0.2f, 0.5f, 0.4f, 0.7f, 0.6f)
    var levels by remember { mutableStateOf(defaultLevels) }
    val isDark = viewModel.isDarkMode
    val eqTextColor = if (isDark) Color.White else Color(0xFF1C1C1E)
    val eqSubTextColor = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Equalizer",
                color = eqTextColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = eqTextColor
                    )
                }
            }
        }
        Text(
            "Adjust frequencies for the perfect sound",
            color = eqSubTextColor,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth().height(250.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bands.forEachIndexed { index, bandName ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "${(levels[index] * 100).toInt()}%",
                        color = eqTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .width(40.dp)
                    ) {
                        Slider(
                            value = levels[index],
                            onValueChange = { newValue ->
                                val newLevels = levels.toMutableList()
                                newLevels[index] = newValue
                                levels = newLevels
                            },
                            modifier = Modifier
                                .graphicsLayer {
                                    rotationZ = -90f
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                }
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        androidx.compose.ui.unit.Constraints(
                                            minWidth = constraints.minHeight,
                                            maxWidth = constraints.maxHeight,
                                            minHeight = constraints.minWidth,
                                            maxHeight = constraints.maxWidth,
                                        )
                                    )
                                    layout(placeable.height, placeable.width) {
                                        placeable.place(-placeable.width, 0)
                                    }
                                },
                            colors = SliderDefaults.colors(
                                thumbColor = viewModel.primaryColor,
                                activeTrackColor = viewModel.primaryColor,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        bandName,
                        color = eqSubTextColor,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}"""

    if old_eq_view in content:
        content = content.replace(old_eq_view, new_eq_view)
    else:
        print("WARN: old_eq_view not found")

    with open(file_path, "w", encoding="utf-8") as f:
        f.write(content)
    print("Part 2 changes applied successfully")

if __name__ == "__main__":
    main()
