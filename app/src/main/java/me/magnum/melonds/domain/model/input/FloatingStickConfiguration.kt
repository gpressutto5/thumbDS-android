package me.magnum.melonds.domain.model.input

data class FloatingStickConfiguration(
    val isStickEnabled: Boolean,
    val isTapToAEnabled: Boolean,
    val allowDiagonals: Boolean,
    /** Whether B is held while the stick is pushed all the way. In many games this makes the character run */
    val runWhenFullyPushed: Boolean = false,
) {
    val isEnabled get() = isStickEnabled || isTapToAEnabled

    companion object {
        val DISABLED = FloatingStickConfiguration(isStickEnabled = false, isTapToAEnabled = false, allowDiagonals = false)
    }
}
