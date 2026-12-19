package com.nexus.fieldterminal.institutions

object Categories {
    val all = linkedMapOf("CARABINEROS" to "#16A34A", "PDI" to "#2563EB", "SALUD" to "#EAB308", "BOMBEROS" to "#9333EA", "EMBAJADA EEUU" to "#DC2626")
    fun color(c: String) = all[c] ?: "#FFFFFF"
}
