package org.relay.mesh.sdk.internal.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bulletins",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["issuedAt"]),
        Index(value = ["isVerified"])
    ]
)
data class BulletinEntity(
    @PrimaryKey
    val id: String,
    val issuerId: String,
    val title: String,
    val body: String,
    val severity: String, // CRITICAL, WARNING, ADVISORY
    val issuedAt: Long,
    val expiresAt: Long,
    val signature: String,
    val isVerified: Boolean,
    val isOfficial: Boolean,
    val rejectionReason: String? = null
)

