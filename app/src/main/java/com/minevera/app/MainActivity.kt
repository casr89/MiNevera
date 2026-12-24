package com.minevera.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.minevera.app.data.Notificaciones
import com.minevera.app.ui.MiNeveraNav
import com.minevera.app.ui.MiNeveraTheme

class MainActivity : ComponentActivity() {

    /** Id del alimento cuya notificación ha abierto la app (si procede). */
    private var alimentoDesdeAviso by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        alimentoDesdeAviso = intent?.getStringExtra(Notificaciones.EXTRA_ALIMENTO_ID)
        intent?.removeExtra(Notificaciones.EXTRA_ALIMENTO_ID)

        val repositorio = (application as MiNeveraApp).repositorio

        setContent {
            MiNeveraTheme {
                MiNeveraNav(
                    repositorio = repositorio,
                    alimentoDesdeAviso = alimentoDesdeAviso,
                    onAvisoConsumido = { alimentoDesdeAviso = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val id = intent.getStringExtra(Notificaciones.EXTRA_ALIMENTO_ID)
        if (id != null) {
            alimentoDesdeAviso = id
            intent.removeExtra(Notificaciones.EXTRA_ALIMENTO_ID)
        }
    }
}
