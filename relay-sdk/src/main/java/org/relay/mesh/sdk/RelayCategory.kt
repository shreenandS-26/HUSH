package org.relay.mesh.sdk

enum class RelayCategory(val wireName: String) {
    MEDICAL("medical"),
    RESCUE("rescue"),
    FOOD_WATER("food_water"),
    SHELTER("shelter"),
    INFO("info");

    companion object {
        fun fromWireName(wireName: String): RelayCategory {
            return entries.firstOrNull { it.wireName.equals(wireName, ignoreCase = true) } ?: INFO
        }
    }
}
