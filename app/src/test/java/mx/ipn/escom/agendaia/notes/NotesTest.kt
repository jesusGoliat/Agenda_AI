package mx.ipn.escom.agendaia.notes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FakeNoteDao : NoteDao {
    private val items = MutableStateFlow<List<NoteEntity>>(emptyList())
    private var nextId = 1L

    override suspend fun insert(note: NoteEntity): Long {
        val saved = note.copy(id = nextId++)
        items.value = items.value + saved
        return saved.id
    }
    override suspend fun update(note: NoteEntity) { items.value = items.value.map { if (it.id == note.id) note else it } }
    override suspend fun delete(note: NoteEntity) { items.value = items.value.filterNot { it.id == note.id } }
    override fun observeAll(): Flow<List<NoteEntity>> = items.map { l -> l.sortedByDescending { it.updatedAt } }
    override suspend fun search(text: String): List<NoteEntity> =
        items.value.filter { it.title.contains(text, true) || it.content.contains(text, true) }.sortedByDescending { it.updatedAt }
    override suspend fun getById(id: Long): NoteEntity? = items.value.firstOrNull { it.id == id }
}

class NotesTest {
    private var now = 1_000L
    private val dao = FakeNoteDao()
    private val repo = NoteRepository(dao) { now++ }

    @Test fun addAndGet() = runTest {
        val id = repo.add("  Examen ", "Repasar integrales", "Estudio")
        val n = dao.getById(id)!!
        assertEquals("Examen", n.title)
        assertEquals("Estudio", n.category)
    }

    @Test fun rejectsEmptyAndTooLong() = runTest {
        for ((t, c) in listOf("" to "", "  " to " ", "a".repeat(121) to "x", "t" to "a".repeat(4001))) {
            try { repo.add(t, c, "Personal"); fail("debió fallar") } catch (e: IllegalArgumentException) { }
        }
        repo.add("", "solo contenido", "Salud")
        repo.add("solo título", "", "Salud")
    }

    @Test fun updateKeepsCreatedAt() = runTest {
        val id = repo.add("a", "b", "Personal")
        val old = dao.getById(id)!!
        repo.update(old, "nuevo", "b", "Trabajo")
        val n = dao.getById(id)!!
        assertEquals("nuevo", n.title)
        assertEquals(old.createdAt, n.createdAt)
        assertTrue(n.updatedAt > old.updatedAt)
    }

    @Test fun searchIsCaseInsensitive() = runTest {
        repo.add("Mate", "Repasar INTEGRALES", "Estudio")
        repo.add("Compras", "leche", "Personal")
        assertEquals(1, repo.search("integrales").size)
        assertEquals(0, repo.search("zzz").size)
    }

    @Test fun guardarNotaOk() = runTest {
        val tool = GuardarNotaTool(repo)
        val args = buildJsonObject { put("titulo", "Repasar integrales"); put("categoria", "Estudio") }
        assertEquals("Guardar nota “Repasar integrales”", tool.summarize(args))
        val r = tool.execute(args)
        assertTrue(r.message, r.ok)
        assertEquals(1, repo.search("integrales").size)
    }

    @Test fun guardarNotaSinTitulo() = runTest {
        val r = GuardarNotaTool(repo).execute(buildJsonObject { put("contenido", "algo") })
        assertFalse(r.ok)
    }

    @Test fun buscarNotas() = runTest {
        repo.add("Repasar integrales", "capítulo 5", "Estudio")
        val tool = BuscarNotasTool(repo)
        val r = tool.execute(buildJsonObject { put("texto", "integrales") })
        assertTrue(r.ok)
        assertTrue(r.message.contains("integrales"))
        assertEquals(1, (r.data as JsonArray).size)
        assertEquals("Repasar integrales", r.data!!.jsonArray[0].jsonObject["titulo"]!!.let { (it as JsonPrimitive).content })
        val empty = tool.execute(buildJsonObject { put("texto", "xyz") })
        assertTrue(empty.ok)
        assertEquals(0, (empty.data as JsonArray).size)
        assertFalse(tool.execute(JsonObject(emptyMap())).ok)
    }

    private val text: (Int, Array<out Any>) -> String = { res, args ->
        when (res) {
            R.string.notas_tool_no_encontrada -> "No se encontró la nota con ID ${args.single()}."
            R.string.notas_tool_resumen_eliminar -> "Eliminar nota «${args[0]}» (ID ${args[1]})."
            else -> "mensaje $res ${args.joinToString()}"
        }
    }

    @Test fun actualizarSoloElContenidoConservaLoDemas() = runTest {
        val id = repo.add("Repasar", "capítulo 5", "Estudio")
        val before = dao.getById(id)!!
        val r = ActualizarNotaTool(repo, text).execute(buildJsonObject { put("id_nota", id); put("contenido", "capítulo 6") })
        assertTrue(r.message, r.ok)
        val after = dao.getById(id)!!
        assertEquals("capítulo 6", after.content)
        assertEquals("Repasar", after.title)
        assertEquals("Estudio", after.category)
        assertEquals(before.createdAt, after.createdAt)
    }

    @Test fun idInexistenteNoModificaNada() = runTest {
        val id = repo.add("Mate", "integrales", "Estudio")
        val args = buildJsonObject { put("id_nota", 999); put("contenido", "x") }
        for (tool in listOf(ActualizarNotaTool(repo, text), EliminarNotaTool(repo, text))) {
            val r = tool.execute(args)
            assertFalse(r.ok)
            assertEquals("No se encontró la nota con ID 999.", r.message)
        }
        assertEquals("integrales", dao.getById(id)!!.content)
    }

    @Test fun actualizarSinCambiosOConCategoriaInvalidaFalla() = runTest {
        val id = repo.add("Mate", "integrales", "Estudio")
        val tool = ActualizarNotaTool(repo, text)
        assertFalse(tool.execute(buildJsonObject { put("id_nota", id) }).ok)
        assertFalse(tool.execute(buildJsonObject { put("id_nota", id); put("categoria", "Otra") }).ok)
        assertEquals("Estudio", dao.getById(id)!!.category)
    }

    @Test fun eliminarBorraSoloLaNotaIndicada() = runTest {
        val first = repo.add("Mate", "integrales", "Estudio")
        val second = repo.add("Compras", "leche", "Personal")
        val tool = EliminarNotaTool(repo, text)
        val args = buildJsonObject { put("id_nota", first) }
        assertEquals("Eliminar nota «Mate» (ID $first).", tool.prepareSummary(args))
        assertTrue(tool.execute(args).ok)
        assertEquals(null, dao.getById(first))
        assertEquals("Compras", dao.getById(second)!!.title)
    }

    @Test fun buscarDevuelveElIdDeCadaNota() = runTest {
        val a = repo.add("Mate 1", "integrales", "Estudio")
        val b = repo.add("Mate 2", "integrales dobles", "Estudio")
        val r = BuscarNotasTool(repo).execute(buildJsonObject { put("texto", "integrales") })
        val ids = r.data!!.jsonArray.map { (it.jsonObject["id_nota"] as JsonPrimitive).content.toLong() }.toSet()
        assertEquals(setOf(a, b), ids)
        assertTrue(r.message.contains("(id $a)"))
    }

    @Test fun editarYEliminarPidenConfirmacionYExigenId() {
        for (tool in listOf(ActualizarNotaTool(repo, text), EliminarNotaTool(repo, text))) {
            assertTrue(tool.requiresConfirmation)
            assertEquals(listOf("id_nota"), tool.parameters["required"]!!.jsonArray.map { (it as JsonPrimitive).content })
        }
    }

    @Test fun schemas() {
        val g = GuardarNotaTool(repo)
        val b = BuscarNotasTool(repo)
        assertTrue(g.requiresConfirmation)
        assertFalse(b.requiresConfirmation)
        assertEquals("guardar_nota", g.name)
        assertEquals("buscar_notas", b.name)
        assertEquals(listOf("titulo"), g.parameters["required"]!!.jsonArray.map { (it as JsonPrimitive).content })
        assertEquals(listOf("texto"), b.parameters["required"]!!.jsonArray.map { (it as JsonPrimitive).content })
        assertTrue(g.parameters["properties"]!!.jsonObject.keys.containsAll(listOf("titulo", "contenido", "categoria")))
    }
}
