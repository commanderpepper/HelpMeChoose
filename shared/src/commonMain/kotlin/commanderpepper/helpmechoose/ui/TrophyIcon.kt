package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.ic_trophy
import commanderpepper.helpmechoose.resources.trophy_bronze
import commanderpepper.helpmechoose.resources.trophy_gold
import commanderpepper.helpmechoose.resources.trophy_silver
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A gold, silver or bronze trophy. The caller sets the size. */
@Composable
fun TrophyIcon(trophy: Trophy, modifier: Modifier = Modifier) {
    val (color, label) = when (trophy) {
        Trophy.GOLD -> Color(0xFFFFD700) to Res.string.trophy_gold
        Trophy.SILVER -> Color(0xFFC0C0C0) to Res.string.trophy_silver
        Trophy.BRONZE -> Color(0xFFCD7F32) to Res.string.trophy_bronze
    }
    Image(
        modifier = modifier,
        painter = painterResource(Res.drawable.ic_trophy),
        colorFilter = ColorFilter.tint(color),
        contentDescription = stringResource(label)
    )
}
