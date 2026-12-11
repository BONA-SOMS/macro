package com.bonasoms.macro

data class MacroAction(
    val x: Float,
    val y: Float,
    val delayMs: Long,
    val label: String = ""
)
