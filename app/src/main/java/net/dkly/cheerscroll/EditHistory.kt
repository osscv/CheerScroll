package net.dkly.cheerscroll

import androidx.compose.runtime.mutableStateListOf

/**
 * Undo for the editor. Call [record] whenever the sign settles (edits are debounced, so dragging
 * a slider is one step, not a hundred). Screen brightness is a device setting rather than part of
 * the design, so it never creates a step and survives an undo.
 */
class EditHistory(initial: SignConfig, private val limit: Int = 50) {
    private val settled = mutableStateListOf(initial.design())

    fun canUndo(current: SignConfig): Boolean = settled.size > 1 || current.design() != settled.last()

    fun record(current: SignConfig) {
        val design = current.design()
        if (design == settled.last()) return
        settled.add(design)
        if (settled.size > limit + 1) settled.removeAt(0)
    }

    /** The sign one step back. Edits that have not settled yet count as a step of their own. */
    fun undo(current: SignConfig): SignConfig {
        if (current.design() == settled.last() && settled.size > 1) settled.removeAt(settled.lastIndex)
        return settled.last().copy(brightnessBoost = current.brightnessBoost)
    }

    private fun SignConfig.design() = copy(brightnessBoost = false)
}
