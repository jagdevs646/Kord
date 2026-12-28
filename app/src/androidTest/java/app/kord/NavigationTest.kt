package app.kord

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createComposeRule()
    @Test fun systemAudioNavigation() {
        compose.setContent {
            KordTheme("Light") {
                KordApp(BluetoothState(), RoutingCapabilities(false, "Unavailable", emptyList()))
            }
        }
        compose.onNodeWithText("Open system output selector").assertExists()
        compose.onNodeWithText("Pair devices").performScrollTo().performClick()
        compose.onNodeWithText("Available nearby").assertExists()
        compose.onNodeWithText("Permission guide").performScrollTo().performClick()
        compose.onNodeWithText("Redmi / Xiaomi").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Quick controls").performScrollTo().performClick()
        compose.onNodeWithText("Media output").assertExists()
        compose.onNodeWithText("Quiet mode").assertExists()
    }
}