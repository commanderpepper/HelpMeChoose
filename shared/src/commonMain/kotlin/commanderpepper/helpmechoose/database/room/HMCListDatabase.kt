package commanderpepper.helpmechoose.database.room

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.RelationConverter

/**
 * File name of the database. Android has used this name since the app's first release,
 * so changing it would lose everyone's saved lists.
 */
const val DATABASE_FILE_NAME = "database.db"
private const val DATABASE_VERSION = 1

@Database(entities = [HMCLists::class, HMCListsValues::class], version = DATABASE_VERSION)
@TypeConverters(RelationConverter::class)
@ConstructedBy(HMCListDatabaseConstructor::class)
abstract class HMCListDatabase : RoomDatabase() {
    abstract fun hmcDao(): HMCListDAO
}

// Room's compiler generates the actual implementations for each target.
@Suppress("KotlinNoActualForExpect")
expect object HMCListDatabaseConstructor : RoomDatabaseConstructor<HMCListDatabase> {
    override fun initialize(): HMCListDatabase
}
