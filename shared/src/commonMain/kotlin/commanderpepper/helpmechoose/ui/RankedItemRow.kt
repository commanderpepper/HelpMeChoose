package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.points
import org.jetbrains.compose.resources.pluralStringResource

/** Size of the trophies in ranked rows: all three the same, unlike the detail screen. */
private val RowTrophySize = 20.dp

/**
 * One ranked item: its trophy (or a gap the same size, so names line up), its name, and its points.
 * Used by the home cards and the live ranking on the Sort screen.
 *
 * [badge], if given, is drawn between the name and the points. The Sort screen uses it to show
 * which way an item just moved.
 */
@Composable
fun RankedItemRow(
    item: RankedItem,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (item.trophy != null) {
            TrophyIcon(trophy = item.trophy, modifier = Modifier.size(RowTrophySize))
        } else {
            Spacer(modifier = Modifier.size(RowTrophySize))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyLarge
        )
        if (badge != null) {
            badge()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = pluralStringResource(Res.plurals.points, item.points, item.points),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
