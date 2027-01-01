package ru.checktheplants.leika.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.checktheplants.leika.R

private data class NavTab(val route: String, val label: String, val icon: Int)


@Composable
fun WebMobileNav(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit
) {
    val haptics = LocalHaptics.current
    val tabs = listOf(
        NavTab("home", "Главная", R.drawable.ic_nav_home),
        NavTab("chat", "Чат с ИИ", R.drawable.ic_nav_chat),
        NavTab("profile", "Профиль", R.drawable.ic_nav_profile)
    )
    val shape = RoundedCornerShape(11.dp)

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 376.dp || LocalDensity.current.fontScale > 1.06f
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tabs.forEach { tab ->
                        val active = currentRoute == tab.route
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .then(
                                    if (active) {
                                        Modifier
                                            .shadow(2.dp, shape, clip = false)
                                            .clip(shape)
                                            .background(MaterialTheme.colorScheme.surface)
                                    } else {
                                        Modifier.clip(shape)
                                    }
                                )
                                .selectable(
                                    selected = active,
                                    role = Role.Tab
                                ) {
                                    haptics?.tick()
                                    onSelect(tab.route)
                                }
                                .padding(horizontal = if (compact) 1.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (!compact) {
                                Icon(
                                    painter = painterResource(tab.icon),
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(5.dp))
                            }
                            Text(
                                text = tab.label,
                                color = if (active) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                fontSize = if (compact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = if (compact) 3 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF7C9082))
                        .clickable(
                            onClickLabel = "Добавить растение",
                            role = Role.Button
                        ) {
                            haptics?.click()
                            onAdd()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_plus),
                        contentDescription = "Добавить растение",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
