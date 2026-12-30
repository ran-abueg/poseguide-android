package guide.pose

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

enum class Appearance { System, Light, Dark }

private val inter=FontFamily(
    Font(R.font.inter_400),Font(R.font.inter_500,FontWeight.Medium),
    Font(R.font.inter_600,FontWeight.SemiBold),Font(R.font.inter_700,FontWeight.Bold)
)
private val typography=Typography().run {
    copy(
        displayLarge=displayLarge.copy(fontFamily=inter),
        displayMedium=displayMedium.copy(fontFamily=inter),
        displaySmall=displaySmall.copy(fontFamily=inter),
        headlineLarge=headlineLarge.copy(fontFamily=inter),
        headlineMedium=headlineMedium.copy(fontFamily=inter),
        headlineSmall=headlineSmall.copy(fontFamily=inter),
        titleLarge=titleLarge.copy(fontFamily=inter),
        titleMedium=titleMedium.copy(fontFamily=inter),
        titleSmall=titleSmall.copy(fontFamily=inter),
        bodyLarge=bodyLarge.copy(fontFamily=inter),
        bodyMedium=bodyMedium.copy(fontFamily=inter),
        bodySmall=bodySmall.copy(fontFamily=inter),
        labelLarge=labelLarge.copy(fontFamily=inter),
        labelMedium=labelMedium.copy(fontFamily=inter),
        labelSmall=labelSmall.copy(fontFamily=inter)
    )
}

private val day=lightColorScheme(
    primary=Color(0xff4544ce),background=Color(0xfff7f8fe),onBackground=Color(0xff141526),
    surface=Color.White,onSurface=Color(0xff141526),onSurfaceVariant=Color(0xff595d72),
    surfaceVariant=Color(0xffe4e6f3),surfaceContainer=Color(0xfff6f6ff),
    surfaceContainerHigh=Color(0xfff1f2fa),outline=Color(0xff75778d)
)
private val evening=darkColorScheme(
    primary=Color(0xffbabaff),background=Color(0xff0b0b12),onBackground=Color(0xfff6f6ff),
    surface=Color(0xff20212d),onSurface=Color(0xfff6f6ff),onSurfaceVariant=Color(0xffb4b6ca),
    surfaceVariant=Color(0xff2b2d3e),surfaceContainer=Color(0xff222330),
    surfaceContainerHigh=Color(0xff303144),outline=Color(0xff9093ad)
)
internal val colors:ColorScheme @Composable get()=MaterialTheme.colorScheme
internal val isNight:Boolean @Composable get()=colors.background.luminance()<.5f

@Composable
internal fun PoseTheme(dark:Boolean,content:@Composable ()->Unit) {
    MaterialTheme(colorScheme=if(dark) evening else day,typography=typography,content=content)
}

@Composable
internal fun AppearanceMenu(library:LibraryState) {
    var expanded by remember { mutableStateOf(false) }
    val color=colors.onSurface
    Box {
        IconButton({ expanded=true },Modifier.semantics { contentDescription="Appearance, ${library.appearance}" }) {
            Canvas(Modifier.size(19.dp)) {
                drawCircle(color,style=Stroke(1.8.dp.toPx()))
                drawArc(color,90f,180f,true)
            }
        }
        DropdownMenu(expanded,{ expanded=false },shape=RoundedCornerShape(22.dp)) {
            Text("Appearance",Modifier.padding(horizontal=18.dp,vertical=8.dp),
                style=MaterialTheme.typography.labelMedium,color=colors.onSurfaceVariant)
            Appearance.entries.forEach { option ->
                val active=option==library.appearance
                DropdownMenuItem({ Text(option.name) },onClick={
                    library.setMode(option)
                    expanded=false
                },trailingIcon={ if(active) Icon(Icons.Default.Check,"Selected",tint=colors.primary) })
            }
        }
    }
}
