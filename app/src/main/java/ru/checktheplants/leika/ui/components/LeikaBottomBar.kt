package ru.checktheplants.leika.ui.components

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.checktheplants.leika.R

private data class Tab(
    val route: String,
    val label: String,
    val icon: Int,
    val badge: Int = 0
)

@Composable
fun LeikaBottomBar(
    currentRoute: String?,
    unreadCount: Int,
    onSelect: (String) -> Unit
) {
    val tabs = listOf(
        Tab("home", "Растения", R.drawable.ic_tab_home),
        Tab("chat", "Чат", R.drawable.ic_tab_chat),
        Tab("notifications", "Уведомления", R.drawable.ic_tab_bell, unreadCount),
        Tab("profile", "Профиль", R.drawable.ic_tab_person)
    )
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onSelect(tab.route) },
                icon = {
                    if (tab.badge > 0) {
                        BadgedBox(badge = { Badge { Text(if (tab.badge > 99) "99+" else tab.badge.toString()) } }) {
                            Icon(painterResource(tab.icon), contentDescription = tab.label)
                        }
                    } else {
                        Icon(painterResource(tab.icon), contentDescription = tab.label)
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
