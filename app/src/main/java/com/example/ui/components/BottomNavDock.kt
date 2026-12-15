package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MainNavTab {
    HOME,
    SETTINGS,
    PROFILE,
    COMMUNITY
}

@Composable
fun BottomNavDock(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    onAddProject: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left floating pill bar with 4 icons matching reference screenshot
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = CardPurple,
            shadowElevation = 8.dp,
            modifier = Modifier
                .weight(1f)
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockNavIcon(
                    icon = Icons.Rounded.Home,
                    contentDescription = "Home",
                    selected = selectedTab == MainNavTab.HOME,
                    tag = "nav_home",
                    onClick = { onSelectTab(MainNavTab.HOME) }
                )
                DockNavIcon(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    selected = selectedTab == MainNavTab.SETTINGS,
                    tag = "nav_settings",
                    onClick = { onSelectTab(MainNavTab.SETTINGS) }
                )
                DockNavIcon(
                    icon = Icons.Rounded.AccountCircle,
                    contentDescription = "Profile",
                    selected = selectedTab == MainNavTab.PROFILE,
                    tag = "nav_profile",
                    onClick = { onSelectTab(MainNavTab.PROFILE) }
                )
                DockNavIcon(
                    icon = Icons.Rounded.SportsEsports,
                    contentDescription = "Community Games",
                    selected = selectedTab == MainNavTab.COMMUNITY,
                    tag = "nav_community",
                    onClick = { onSelectTab(MainNavTab.COMMUNITY) }
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        // Right scalloped lavender '+' button drawn safely on Canvas
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(CircleShape)
                .clickable(onClick = onAddProject)
                .testTag("add_project_button"),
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
                contentDescription = "Add new project",
                tint = DeepPlumDark,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
private fun DockNavIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFF9A7CE8) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else DeepPlumDark,
            modifier = Modifier.size(28.dp)
        )
    }
}
