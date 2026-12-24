package commanderpepper.helpmechoose.ui.navigation

import kotlinx.serialization.Serializable

/** Home screen: all saved lists. */
@Serializable
data object HomeRoute

/** Create a new list. */
@Serializable
data object NewListRoute

/** Ranked results for one list. */
@Serializable
data class DetailRoute(val listId: String)

/** Pairwise sorting for one list. */
@Serializable
data class SortRoute(val listId: String)
