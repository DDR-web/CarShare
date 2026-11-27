package com.example.data.vehicle

import com.example.R

enum class PropulsionType {
    FUEL,
    BATTERY
}

data class VehicleModel(
    val id: String,
    val name: String,
    val imageRes: Int,
    val defaultPropulsion: PropulsionType
)

object VehicleCatalog {
    val SKODA_FABIA = VehicleModel(
        id = "skoda_fabia",
        name = "Skoda Fabia",
        imageRes = R.drawable.car_skoda_fabia,
        defaultPropulsion = PropulsionType.FUEL
    )

    val PEUGEOT_207 = VehicleModel(
        id = "peugeot_207",
        name = "Peugeot 207",
        imageRes = R.drawable.car_peugeot_207,
        defaultPropulsion = PropulsionType.FUEL
    )

    val AVAILABLE_VEHICLES = listOf(SKODA_FABIA, PEUGEOT_207)

    /** Returns the vehicle with the given id, or null when unknown (callers fall back to the default). */
    fun findCarById(id: String): VehicleModel? {
        return AVAILABLE_VEHICLES.find { it.id.equals(id, ignoreCase = true) }
    }
}
