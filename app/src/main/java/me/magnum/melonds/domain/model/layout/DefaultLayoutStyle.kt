package me.magnum.melonds.domain.model.layout

/**
 * The layout that is generated for the screens where the user has not placed the components.
 */
enum class DefaultLayoutStyle {
    /** Both screens together at the top and the controls at the bottom, within reach of the right thumb */
    STANDARD,
    /** Same controls as [STANDARD], but between the two screens, so that the touch screen is also easy to reach */
    COMFORT,
    /** [STANDARD] for the left thumb */
    STANDARD_LEFT_HANDED,
    /** [COMFORT] for the left thumb */
    COMFORT_LEFT_HANDED,
    /** The default layout of melonDS */
    CLASSIC,
}
