package commanderpepper.helpmechoose.domain.transfer

import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.model.Placing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListTextTest {

    @Test
    fun `a single line is split at commas`() {
        assertEquals(listOf("Juice", "Coffee", "Tea"), parseItems("Juice, Coffee,Tea"))
    }

    @Test
    fun `several lines give one item each, keeping commas inside a line`() {
        assertEquals(listOf("Salt, pepper", "Chili"), parseItems("Salt, pepper\nChili"))
    }

    @Test
    fun `windows line endings and blank lines are fine`() {
        assertEquals(listOf("Juice", "Coffee"), parseItems("Juice\r\n\r\n  Coffee  \r\n"))
    }

    @Test
    fun `list markers are removed but numbers that are part of a name stay`() {
        assertEquals(
            listOf("Juice", "Coffee", "Tea", "Water", "Milk", "7 Up", "1.5 litre bottle"),
            parseItems("- Juice\n• Coffee\n1. Tea\n2) Water\n* Milk\n7 Up\n1.5 litre bottle")
        )
    }

    @Test
    fun `blank items and repeats are dropped, ignoring case`() {
        // The first spelling of a repeated item is the one kept
        assertEquals(listOf("Juice", "tea"), parseItems("Juice, , tea,JUICE, Tea"))
    }

    @Test
    fun `nothing to parse gives no items`() {
        assertEquals(emptyList<String>(), parseItems("  \n , \n"))
    }

    @Test
    fun `the first line can be split off as a name`() {
        assertEquals("Drinks" to "Juice\nCoffee", splitNameLine("\n  Drinks \nJuice\nCoffee"))
        assertNull(splitNameLine("Juice, Coffee"))
    }

    private val drinks = listOf(
        Placing(place = 1, points = 3, names = listOf("Juice")),
        Placing(place = 2, points = 0, names = listOf("Coffee", "Salt, pepper")),
        Placing(place = 4, points = -3, names = listOf("Tea"))
    )

    @Test
    fun `exported items are numbered by place, tied items sharing a number`() {
        assertEquals(
            "Drinks\n1. Juice\n2. Coffee\n2. Salt, pepper\n4. Tea",
            exportText("Drinks", drinks, ExportSettings(numberItems = true))
        )
    }

    @Test
    fun `with numbering off exported items are the bare names`() {
        assertEquals(
            "Drinks\nJuice\nCoffee\nSalt, pepper\nTea",
            exportText("Drinks", drinks, ExportSettings(numberItems = false))
        )
    }

    @Test
    fun `exported text reads back as the same name and items, numbered or not`() {
        listOf(true, false).forEach { numbered ->
            val (name, rest) = splitNameLine(exportText("Drinks", drinks, ExportSettings(numbered)))!!
            assertEquals("Drinks", name)
            assertEquals(listOf("Juice", "Coffee", "Salt, pepper", "Tea"), parseItems(rest))
        }
    }
}
