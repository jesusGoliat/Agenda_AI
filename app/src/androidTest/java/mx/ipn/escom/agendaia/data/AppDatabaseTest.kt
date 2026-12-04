package mx.ipn.escom.agendaia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mx.ipn.escom.agendaia.history.AgentRunEntity
import mx.ipn.escom.agendaia.history.AgentStepEntity
import mx.ipn.escom.agendaia.history.RunStatus
import mx.ipn.escom.agendaia.history.StepKind
import mx.ipn.escom.agendaia.notes.NoteEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private lateinit var db: AppDatabase

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After fun tearDown() = db.close()

    @Test fun insertAndSearchNote() = runTest {
        db.noteDao().insert(NoteEntity(title = "Mate", content = "Repasar Integrales", category = "Estudio", createdAt = 1, updatedAt = 1))
        db.noteDao().insert(NoteEntity(title = "Compras", content = "leche", category = "Personal", createdAt = 2, updatedAt = 2))
        assertEquals(1, db.noteDao().search("integrales").size)
        assertEquals(2, db.noteDao().observeAll().first().size)
    }

    @Test fun deletingRunCascadesToSteps() = runTest {
        val dao = db.historyDao()
        val id = dao.insertRun(AgentRunEntity(instruction = "x", startedAt = 1, status = RunStatus.EN_CURSO.name))
        dao.insertStep(AgentStepEntity(runId = id, at = 2, kind = StepKind.PLAN.name, title = "Plan"))
        dao.insertStep(AgentStepEntity(runId = id, at = 3, kind = StepKind.RESPUESTA.name, title = "Listo"))
        dao.finishRun(id, RunStatus.COMPLETADO.name, 4, "ok")
        val runs = dao.observeRuns().first()
        assertEquals(2, runs.single().steps.size)
        assertEquals("COMPLETADO", runs.single().run.status)
        dao.clearAll()
        assertTrue(dao.observeRuns().first().isEmpty())
        // Si el borrado no fuera en cascada, quedarían pasos huérfanos.
        val cursor = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM agent_steps")
        cursor.moveToFirst()
        assertEquals(0, cursor.getInt(0))
        cursor.close()
    }
}
