package tv.trakt.trakt.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import tv.trakt.trakt.wear.core.checkin.CheckInScreen
import tv.trakt.trakt.wear.ui.theme.TraktTheme

internal class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TraktTheme {
                CheckInScreen()
            }
        }
    }
}
