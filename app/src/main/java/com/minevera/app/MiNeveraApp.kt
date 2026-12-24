package com.minevera.app

import android.app.Application
import com.minevera.app.data.Notificaciones
import com.minevera.app.data.PlanificadorAvisos
import com.minevera.app.data.Repositorio

class MiNeveraApp : Application() {

    lateinit var repositorio: Repositorio
        private set

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanal(this)
        repositorio = Repositorio(this)

        if (repositorio.estado.value.ajustes.avisosActivados) {
            PlanificadorAvisos.programar(this)
            PlanificadorAvisos.revisarAhora(this)
        }
    }
}
