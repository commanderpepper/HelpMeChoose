package commanderpepper.helpmechoose.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A row of the HMCListNames table: one list's id and name. Its pairs are rows of [HMCListsValues].
 *
 * The table and column names are what's already on people's devices, so they stay as they are.
 */
@Entity(tableName = "HMCListNames")
data class HMCLists(
    @PrimaryKey @ColumnInfo(name = "hmclistid") val id: String = "",
    @ColumnInfo(name = "name") val name: String = ""
)
