package commanderpepper.helpmechoose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.waitUntilExactlyOneExists
import commanderpepper.helpmechoose.ui.newlist.NewListTags

/** On the New List screen: types the name, then each item into the "Add item" row followed by Enter. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.fillNewList(name: String, vararg items: String) {
    waitUntilExactlyOneExists(hasTestTag(NewListTags.NAME))
    onNodeWithTag(NewListTags.NAME).performTextInput(name)
    items.forEach { item ->
        onNodeWithTag(NewListTags.ADD_ITEM).performTextInput(item)
        onNodeWithTag(NewListTags.ADD_ITEM).performImeAction()
    }
}
