package re.alon.sorties.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    val labelFr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ACCUEIL("tab_accueil", "Accueil", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORER("tab_explorer", "Explorer", Icons.Rounded.Explore, Icons.Outlined.Explore),
    CREER("tab_creer", "Créer", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline),
    MESSAGES("tab_messages", "Messages", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    PROFIL("tab_profil", "Profil", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
}

object AlonRoutes {
    const val NOTIFICATIONS = "notifications"
    const val ACTIVITY_DETAIL = "activity_detail"
    const val ACTIVITY_EDIT = "activity_edit"
    const val MEMBER_PROFILE = "member_profile"
    const val CHAT_ROOM = "chat_room"
    const val MODERATION = "moderation"
}
