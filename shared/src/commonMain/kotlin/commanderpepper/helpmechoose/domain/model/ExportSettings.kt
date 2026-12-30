package commanderpepper.helpmechoose.domain.model

/**
 * How a list is written out when it's copied.
 *
 * @param numberItems put each item's place in front of it ("1. Juice"). Tied items share a number.
 */
data class ExportSettings(val numberItems: Boolean = true)
