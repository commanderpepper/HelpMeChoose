package commanderpepper.helpmechoose.ui.navigation

import kotlinx.serialization.Serializable

/** Home screen: all saved lists. */
@Serializable
data object HomeRoute

/** Create a new list. */
@Serializable
data object NewListRoute

/** Ranked results for one list, raising the podium into place if [reveal] (straight after a sort). */
@Serializable
data class DetailRoute(val listId: String, val reveal: Boolean = false)

/** The app's options and information about it. */
@Serializable
data object SettingsRoute

/** Change a list's name and items. */
@Serializable
data class EditListRoute(val listId: String)

/** Pairwise sorting for one list: continuing where a sort was left off if [resume], else starting over. */
@Serializable
data class SortRoute(val listId: String, val resume: Boolean = false)
