package org.relay.mesh.sdk.internal.model

enum class MessageCategory(val displayName: String) {
    MEDICAL("Medical"),
    RESCUE("Rescue"),
    FOOD_WATER("Food & Water"),
    SHELTER("Shelter"),
    INFO("Information")
}

enum class UrgencyLevel(val level: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High"),
    CRITICAL(3, "Critical");

    companion object {
        fun fromInt(value: Int): UrgencyLevel = when (value) {
            3 -> CRITICAL
            2 -> HIGH
            1 -> MEDIUM
            else -> LOW
        }
    }
}

enum class DeliveryStatus(val label: String) {
    QUEUED("Queued locally"),
    STORED("Stored on device"),
    FORWARDED("Carried / Forwarded"),
    RECEIVED_BY_GATEWAY("Received by gateway"),
    DELIVERED_TO_DESTINATION("Delivered to destination"),
    FAILED_OR_EXPIRED("Expired / Dropped")
}

enum class MessageKind(val wireValue: String) {
    MESSAGE("msg"),
    BULLETIN("bulletin")
}

enum class PeerConnectionState {
    DISCOVERED,
    CONNECTING,
    CONNECTED,
    DISCONNECTED
}

