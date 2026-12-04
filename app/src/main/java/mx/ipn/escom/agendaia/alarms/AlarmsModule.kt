package mx.ipn.escom.agendaia.alarms

import android.content.Context
import mx.ipn.escom.agendaia.tools.Tool

fun alarmTools(context: Context): List<Tool> = listOf(PonerAlarmaTool(AndroidAlarmLauncher(context.applicationContext)))
