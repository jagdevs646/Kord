package app.kord

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun c(hex: Long) = Color(hex or 0xFF000000)
private val light = lightColorScheme(
    primary=c(0x781F00), onPrimary=c(0xFFFFFF), primaryContainer=c(0x9A3412), onPrimaryContainer=c(0xFFBDA9),
    secondary=c(0x904D00), onSecondary=c(0xFFFFFF), secondaryContainer=c(0xFE932C), onSecondaryContainer=c(0x663500),
    tertiary=c(0x004172), onTertiary=c(0xFFFFFF), tertiaryContainer=c(0x005999), onTertiaryContainer=c(0xABCFFF),
    background=c(0xFBF9F6), onBackground=c(0x1B1C1A), surface=c(0xFBF9F6), onSurface=c(0x1B1C1A),
    surfaceVariant=c(0xFCDCD3), onSurfaceVariant=c(0x57423C), outline=c(0x8B716A), outlineVariant=c(0xDEC0B7),
    surfaceDim=c(0xDBDAD7), surfaceBright=c(0xFBF9F6), surfaceContainerLowest=c(0xFFFFFF),
    surfaceContainerLow=c(0xF5F3F0), surfaceContainer=c(0xEFEEEB), surfaceContainerHigh=c(0xEAE8E5),
    surfaceContainerHighest=c(0xE4E2DF), inverseSurface=c(0x30312F), inverseOnSurface=c(0xF2F0ED),
    inversePrimary=c(0xFFB59F), error=c(0xBA1A1A), onError=c(0xFFFFFF), errorContainer=c(0xFFDAD6), onErrorContainer=c(0x93000A)
)
private val dark = darkColorScheme(
    primary=c(0xFFB59F), onPrimary=c(0x5F1600), primaryContainer=c(0x9A3412), onPrimaryContainer=c(0xFFBDA9),
    secondary=c(0xFFB77D), onSecondary=c(0x4D2600), secondaryContainer=c(0xD97707), onSecondaryContainer=c(0x3C1C00),
    tertiary=c(0xA0CAFF), onTertiary=c(0x003259), tertiaryContainer=c(0x005999), onTertiaryContainer=c(0xABCFFF),
    background=c(0x131412), onBackground=c(0xE4E2DF), surface=c(0x131412), onSurface=c(0xE4E2DF),
    surfaceVariant=c(0x57423C), onSurfaceVariant=c(0xDEC0B7), outline=c(0xA68B83), outlineVariant=c(0x57423C),
    surfaceDim=c(0x131412), surfaceBright=c(0x393938), surfaceContainerLowest=c(0x0E0E0D),
    surfaceContainerLow=c(0x1B1C1A), surfaceContainer=c(0x1F201E), surfaceContainerHigh=c(0x2A2A28),
    surfaceContainerHighest=c(0x343533), inverseSurface=c(0xE4E2DF), inverseOnSurface=c(0x30312F),
    inversePrimary=c(0xA53C19), error=c(0xFFB4AB), onError=c(0x690005), errorContainer=c(0x93000A), onErrorContainer=c(0xFFDAD6)
)
private val heading = FontFamily(Font(R.font.plus_jakarta))
private val body = FontFamily(Font(R.font.instrument_sans))
val monoStyle = TextStyle(fontFamily=FontFamily(Font(R.font.spline_mono)), fontSize=12.sp, lineHeight=16.sp)
private val type = Typography(
    headlineMedium=TextStyle(fontFamily=heading, fontWeight=FontWeight.Bold, fontSize=24.sp, lineHeight=30.sp),
    headlineSmall=TextStyle(fontFamily=heading, fontWeight=FontWeight.SemiBold, fontSize=20.sp, lineHeight=26.sp),
    titleLarge=TextStyle(fontFamily=heading, fontWeight=FontWeight.SemiBold, fontSize=20.sp, lineHeight=26.sp),
    titleMedium=TextStyle(fontFamily=heading, fontWeight=FontWeight.SemiBold, fontSize=16.sp, lineHeight=22.sp),
    bodyLarge=TextStyle(fontFamily=body, fontSize=16.sp, lineHeight=22.sp),
    bodyMedium=TextStyle(fontFamily=body, fontSize=14.sp, lineHeight=20.sp),
    bodySmall=TextStyle(fontFamily=body, fontSize=12.sp, lineHeight=16.sp),
    labelLarge=TextStyle(fontFamily=body, fontWeight=FontWeight.SemiBold, fontSize=14.sp, lineHeight=18.sp),
    labelSmall=TextStyle(fontFamily=body, fontWeight=FontWeight.SemiBold, fontSize=12.sp, lineHeight=16.sp)
)
@Composable fun KordTheme(darkMode: String, content: @Composable () -> Unit) {
    val isDark = when (darkMode) { "Dark" -> true; "Light" -> false; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme=if (isDark) dark else light, typography=type, content=content)
}
