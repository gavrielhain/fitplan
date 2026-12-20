package com.fitplan.app

import com.fitplan.app.data.AppJson
import com.fitplan.app.data.RemoteConfigData
import com.fitplan.app.library.ExerciseLibrary
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RemoteConfigTest {
    /** The committed remote/config.json must always parse, or every installed app would ignore it. */
    @Test
    fun committedConfigParses() {
        val f = listOf(File("../remote/config.json"), File("remote/config.json")).first { it.exists() }
        val cfg = AppJson.decodeFromString(RemoteConfigData.serializer(), f.readText())
        assertTrue(cfg.version >= 1)
        cfg.exercises.forEach { e -> assertTrue("duplicate id ${e.id}", ExerciseLibrary.builtIn.none { it.id == e.id }) }
    }

    @Test
    fun exerciseRoundTrips() {
        val e = ExerciseLibrary.builtIn.first()
        val json = AppJson.encodeToString(com.fitplan.app.model.Exercise.serializer(), e)
        assertNotNull(AppJson.decodeFromString(com.fitplan.app.model.Exercise.serializer(), json))
        File("build/example-exercise.json").writeText(json)
    }
}
