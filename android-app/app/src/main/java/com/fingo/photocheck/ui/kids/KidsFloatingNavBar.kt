package com.fingo.photocheck.ui.kids

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fingo.photocheck.R
import com.fingo.photocheck.ui.theme.PhotoCheckThemeTokens

enum class KidsTab {
    FEED,
    ALBUMS
}

@Composable
fun KidsFloatingNavBar(
    selectedTab: KidsTab,
    onSelectTab: (KidsTab) -> Unit,
    onOpenParentLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PhotoCheckThemeTokens.colors
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = tokens.glassBackground,
            border = BorderStroke(1.dp, tokens.borderStrong),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingNavItem(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = stringResource(R.string.kids_nav_feed),
                    isSelected = selectedTab == KidsTab.FEED,
                    onClick = { onSelectTab(KidsTab.FEED) }
                )

                FloatingNavItem(
                    icon = Icons.Rounded.Folder,
                    label = stringResource(R.string.kids_nav_albums),
                    isSelected = selectedTab == KidsTab.ALBUMS,
                    onClick = { onSelectTab(KidsTab.ALBUMS) }
                )

                val lockDesc = stringResource(R.string.kids_nav_parent)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onOpenParentLock
                        )
                        .semantics { contentDescription = lockDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.onBackground else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "navItemBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.background else colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "navItemFg"
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(containerColor)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
                contentDescription = label
            }
            .padding(horizontal = if (isSelected) 18.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
