package com.linkecosystem.linkviewer.data.model

/**
 * Reading mode for a file. Both a global default and a per-file override
 * are stored (see [FileSettings] and the DataStore-backed global settings).
 */
enum class ReadingMode(val value: Int) {
    CONTINUOUS(0),
    SINGLE_PAGE(1);

    companion object {
        fun from(value: Int?): ReadingMode = when (value) {
            1 -> SINGLE_PAGE
            else -> CONTINUOUS
        }
    }
}

/**
 * Color theme applied while rendering a PDF.
 */
enum class ColorMode(val value: Int) {
    DARK(0),
    SEPIA(1),
    NIGHT(2);

    companion object {
        fun from(value: Int?): ColorMode = when (value) {
            1 -> SEPIA
            2 -> NIGHT
            else -> DARK
        }
    }
}

/**
 * View mode for the Library screen.
 */
enum class LibraryView(val value: Int) {
    GRID(0),
    LIST(1);

    companion object {
        // Default to LIST: spec says "default to a clean organized list layout, not a card grid"
        fun from(value: Int?): LibraryView = when (value) {
            0 -> GRID
            1 -> LIST
            else -> LIST
        }
    }
}
