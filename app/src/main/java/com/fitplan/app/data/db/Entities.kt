package com.fitplan.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayIndex: Int,
    val dayTitle: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val isDeload: Boolean = false,
    val totalVolumeKg: Double = 0.0,
    val prCount: Int = 0,
    val note: String? = null,
)

@Serializable
@Entity(tableName = "sets", indices = [Index("sessionId"), Index("exerciseId")])
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: String,
    val exerciseOrder: Int,
    val setIndex: Int,
    /** Always stored in kilograms (0 for pure bodyweight). */
    val weightKg: Double,
    val reps: Int,
    val rir: Int? = null,
    val isPr: Boolean = false,
    val loggedAt: Long,
)

@Serializable
@Entity(tableName = "body_weight")
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val kg: Double,
)

/** A logged set together with its session date. */
data class SetWithDate(
    @Embedded val set: SetEntity,
    @ColumnInfo(name = "date") val date: Long,
)
