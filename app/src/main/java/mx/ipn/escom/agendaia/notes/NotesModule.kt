package mx.ipn.escom.agendaia.notes

import android.content.Context
import mx.ipn.escom.agendaia.data.AppDatabase
import mx.ipn.escom.agendaia.tools.Tool

/** Repositorio de notas sobre la base Room compartida. */
fun notesRepository(context: Context): NoteRepository = NoteRepository(AppDatabase.get(context).noteDao())

/** Herramientas de notas que el registro ofrece al agente. */
fun notesTools(context: Context): List<Tool> {
    val repo = notesRepository(context)
    val text: (Int, Array<out Any>) -> String = { res, args -> context.applicationContext.getString(res, *args) }
    return listOf(GuardarNotaTool(repo), BuscarNotasTool(repo), ActualizarNotaTool(repo, text), EliminarNotaTool(repo, text))
}
