package com.carthigan.locallite.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable

// Type-safe route definitions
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
            // Placeholder — will be replaced in Task 13
            androidx.compose.material3.Text("Conversation List")
        }
        composable<ChatRoute> {
            // Placeholder — will be replaced in Task 12
            androidx.compose.material3.Text("Chat")
        }
        composable<SettingsRoute> {
            // Placeholder — will be replaced in Task 14
            androidx.compose.material3.Text("Settings")
        }
    }
}
