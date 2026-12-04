package mx.ipn.escom.agendaia

import android.app.Application
import android.content.Context
import android.os.StrictMode
import mx.ipn.escom.agendaia.di.AppContainer

class AgendaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            // Avisa en logcat si alguna llamada de red ocurre en el hilo principal (R17).
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectNetwork().penaltyLog().build())
        }
        container = AppContainer(this)
    }
}

/** Acceso al contenedor de dependencias desde cualquier `Context`. */
val Context.appContainer: AppContainer
    get() = (applicationContext as AgendaApp).container
