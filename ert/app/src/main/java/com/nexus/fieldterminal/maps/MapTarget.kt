package com.nexus.fieldterminal.maps

import kotlinx.coroutines.flow.MutableStateFlow

/** Punto [lat, lon] que otra pantalla pide centrar en el mapa. */
object MapTarget { val target = MutableStateFlow<DoubleArray?>(null) }
