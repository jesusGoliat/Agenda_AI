package mx.ipn.escom.agendaia.history

import android.content.Context
import mx.ipn.escom.agendaia.data.AppDatabase

/** Repositorio del historial sobre la base Room compartida. */
fun historyRepository(context: Context): HistoryRepository = HistoryRepository(AppDatabase.get(context).historyDao())
