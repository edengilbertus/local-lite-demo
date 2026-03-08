package com.carthigan.locallite.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.carthigan.locallite.ui.chat.ChatScreen
import com.carthigan.locallite.ui.conversations.ConversationListScreen
import com.carthigan.locallite.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
object ConversationListRoute

@Serializable
data class ChatRoute(val conversationId: String? = null)

@Serializable
object SettingsRoute

@Composable
fun LocalLiteNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = ConversationListRoute
    ) {
        composable<ConversationListRoute> {
            ConversationListScreen(
                onNavigateToChat = { conversationId ->
                    navController.navigate(ChatRoute(conversationId))
                },
                onNavigateToSettings = {
                    navController.navigate(SettingsRoute)
                }
            )
        }
        composable<ChatRoute> {
            ChatScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
