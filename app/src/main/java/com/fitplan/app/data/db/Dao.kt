package com.fitplan.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Insert
    suspend fun insertSession(s: SessionEntity): Long

    @Update
    suspend fun updateSession(s: SessionEntity)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM sets WHERE sessionId = :id")
    suspend fun deleteSetsOfSession(id: Long)

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun session(id: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun activeSession(): Flow<SessionEntity?>

    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt DESC")
    fun finishedSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun lastFinished(): SessionEntity?

    @Insert
    suspend fun insertSet(s: SetEntity): Long

    @Update
    suspend fun updateSet(s: SetEntity)

    @Delete
    suspend fun deleteSet(s: SetEntity)

    @Query("SELECT * FROM sets WHERE sessionId = :sessionId ORDER BY exerciseOrder, setIndex")
    fun setsForSession(sessionId: Long): Flow<List<SetEntity>>

    @Query("SELECT * FROM sets WHERE sessionId = :sessionId ORDER BY exerciseOrder, setIndex")
    suspend fun setsForSessionOnce(sessionId: Long): List<SetEntity>

    /** Sets of the most recent finished session (other than [excludeSession]) that contains this exercise. */
    @Query(
        """SELECT * FROM sets WHERE exerciseId = :exerciseId AND sessionId = (
            SELECT s.sessionId FROM sets s JOIN sessions ss ON ss.id = s.sessionId
            WHERE s.exerciseId = :exerciseId AND ss.finishedAt IS NOT NULL AND ss.id != :excludeSession
            ORDER BY ss.startedAt DESC LIMIT 1) ORDER BY setIndex"""
    )
    suspend fun lastSetsFor(exerciseId: String, excludeSession: Long): List<SetEntity>

    @Query(
        """SELECT sets.*, sessions.startedAt AS date FROM sets JOIN sessions ON sessions.id = sets.sessionId
           WHERE sets.exerciseId = :exerciseId AND sessions.finishedAt IS NOT NULL AND sessions.id != :excludeSession
           ORDER BY sessions.startedAt"""
    )
    suspend fun historyFor(exerciseId: String, excludeSession: Long = -1): List<SetWithDate>

    @Query(
        """SELECT sets.*, sessions.startedAt AS date FROM sets JOIN sessions ON sessions.id = sets.sessionId
           WHERE sessions.finishedAt IS NOT NULL ORDER BY sessions.startedAt"""
    )
    fun allFinishedSets(): Flow<List<SetWithDate>>

    @Query("SELECT * FROM sessions")
    suspend fun allSessions(): List<SessionEntity>

    @Query("SELECT * FROM sets")
    suspend fun allSets(): List<SetEntity>

    @Insert
    suspend fun insertSessions(list: List<SessionEntity>)

    @Insert
    suspend fun insertSets(list: List<SetEntity>)

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM sets")
    suspend fun clearSets()

    // ---- body weight ----
    @Insert
    suspend fun insertBodyWeight(b: BodyWeightEntity): Long

    @Delete
    suspend fun deleteBodyWeight(b: BodyWeightEntity)

    @Query("SELECT * FROM body_weight ORDER BY date")
    fun bodyWeights(): Flow<List<BodyWeightEntity>>

    @Query("SELECT * FROM body_weight")
    suspend fun allBodyWeights(): List<BodyWeightEntity>

    @Insert
    suspend fun insertBodyWeights(list: List<BodyWeightEntity>)

    @Query("DELETE FROM body_weight")
    suspend fun clearBodyWeights()
}
