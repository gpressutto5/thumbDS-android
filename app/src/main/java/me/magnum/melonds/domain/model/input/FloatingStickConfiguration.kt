package me.magnum.melonds.domain.model.input

data class FloatingStickConfiguration(
    val isStickEnabled: Boolean,
    val isTapToAEnabled: Boolean,
    val allowDiagonals: Boolean,
) {
    val isEnabled get() = isStickEnabled || isTapToAEnabled

    companion object {
        val DISABLED = FloatingStickConfiguration(isStickEnabled = false, isTapToAEnabled = false, allowDiagonals = false)
    }
}
