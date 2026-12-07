package org.relay.mesh.sdk.internal.database

import androidx.room.TypeConverter
import org.relay.mesh.sdk.internal.model.DeliveryStatus
import org.relay.mesh.sdk.internal.model.MessageCategory
import org.relay.mesh.sdk.internal.model.UrgencyLevel

class Converters {
    @TypeConverter
    fun fromCategory(category: MessageCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): MessageCategory = try {
        MessageCategory.valueOf(value)
    } catch (_: Exception) {
        MessageCategory.INFO
    }

    @TypeConverter
    fun fromDeliveryStatus(status: DeliveryStatus): String = status.name

    @TypeConverter
    fun toDeliveryStatus(value: String): DeliveryStatus = try {
        DeliveryStatus.valueOf(value)
    } catch (_: Exception) {
        DeliveryStatus.STORED
    }

    @TypeConverter
    fun fromUrgency(urgency: UrgencyLevel): Int = urgency.level

    @TypeConverter
    fun toUrgency(value: Int): UrgencyLevel = UrgencyLevel.fromInt(value)
}

