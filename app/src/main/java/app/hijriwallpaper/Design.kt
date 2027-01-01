package app.hijriwallpaper

/**
 * Which artwork a given index gets. Pattern and palette both move on with every step, so two
 * consecutive designs never share either one.
 */
data class Design(val pattern: Int, val palette: Int, val seed: Long) {
    companion object {
        const val PATTERNS = 6
        const val PALETTES = 11

        fun of(epochDay: Long, skipped: Int): Design {
            val index = epochDay + skipped
            return Design(
                pattern = Math.floorMod(index, PATTERNS.toLong()).toInt(),
                // A stride of 4 keeps neighbouring days far apart in the colour list.
                palette = Math.floorMod(index * 4, PALETTES.toLong()).toInt(),
                seed = index,
            )
        }
    }
}
