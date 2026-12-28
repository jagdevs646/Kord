package app.kord

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createComposeRule()
    @Test fun playerOpensPairAndGroupScreens() {
        compose.setContent {
            KordTheme("Light") {
                KordApp(PlayerState(), BluetoothState(), null, true, "Light", {}, {}, {}, {}, {}, {}, {})
            }
        }
        compose.onNodeWithText("Pair devices").performScrollTo().performClick()
        compose.onNodeWithText("Available nearby").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Group").performScrollTo().performClick()
        compose.onNodeWithText("Join a group").assertExists()
    }
}
