package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.database.HMCListDataSource
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.Relation
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class HMCDetailViewModel(
    savedStateHandle: SavedStateHandle,
    hmcListDataSource: HMCListDataSource
) : ViewModel() {

    private val listId: String = savedStateHandle.toRoute<DetailRoute>().listId
    private val hmcListsFlow = hmcListDataSource.getHMCList(listId)
    private val hmcListValues = hmcListDataSource.getHMCListsValues(listId)

    val hmcDetailUIState =
        hmcListsFlow.combine(hmcListValues) { list, values ->
            if (list != null && values.isNotEmpty()) {
                HMCDetailUIState.Success(
                    HMCDetailListUI(
                        id = list.id,
                        name = list.name,
                        items = convertHMCListValues(values)
                    )
                )
            } else {
                HMCDetailUIState.Error
            }
        }.catch { emit(HMCDetailUIState.Error) }.flowOn(Dispatchers.IO).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HMCDetailUIState.Loading
        )

    private fun convertHMCListValues(values: List<HMCListsValues>): List<HMCDetailListItem> {
        val map = mutableMapOf<String, Int>()

        values.forEach { value ->
            var pointsKeyOne = map.getOrPut(value.key1) { 0 }
            var pointsKeyTwo = map.getOrPut(value.key2) { 0 }
            when (value.relation) {
                Relation.GREATER -> {
                    pointsKeyOne += 1
                    pointsKeyTwo -= 1
                }

                Relation.LESS -> {
                    pointsKeyOne -= 1
                    pointsKeyTwo += 1
                }

                Relation.EQUAL, Relation.UNANSWERED -> {
                    // No change in points
                }
            }
            map.put(value.key1, pointsKeyOne)
            map.put(value.key2, pointsKeyTwo)
        }

        val sortedList = map.map { (item, itemValue) ->
            item to itemValue
        }.sortedBy { it.second }.asReversed()

        val result = sortedList.map { (itemName, value) ->
            HMCDetailListItem(
                itemName = itemName,
                value = value
            )
        }.mapIndexed { index, hmcDetailListItem ->
            when (index) {
                0 -> hmcDetailListItem.copy(
                    itemSize = 24,
                    textSize = 24,
                    trophy = Trophy.GOLD
                )

                1 -> hmcDetailListItem.copy(
                    itemSize = 20,
                    textSize = 20,
                    trophy = Trophy.SILVER
                )

                2 -> hmcDetailListItem.copy(
                    itemSize = 16,
                    textSize = 16,
                    trophy = Trophy.BRONZE
                )

                else -> hmcDetailListItem
            }
        }

        return result
    }
}

sealed class HMCDetailUIState() {
    object Loading : HMCDetailUIState()
    object Error : HMCDetailUIState()
    data class Success(val hmcDetailList: HMCDetailListUI) : HMCDetailUIState()

}

data class HMCDetailListUI(val id: String, val name: String, val items: List<HMCDetailListItem>)

data class HMCDetailListItem(
    val itemName: String,
    val value: Int,
    val textSize: Int = 12,
    val itemSize: Int = 16,
    val trophy: Trophy? = null
)

/** Trophy for the top three items; the UI picks the icon and colour. */
enum class Trophy { GOLD, SILVER, BRONZE }