package com.minevera.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/**
 * Única fuente de verdad de la app. Guarda todo en un JSON dentro de filesDir
 * (nada de red, nada de cuentas) y expone el estado como StateFlow para Compose.
 */
class Repositorio(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val archivo = File(context.filesDir, "nevera.json")
    private val carpetaFotos = Imagenes.carpetaFotos(context)

    private val _estado = MutableStateFlow(cargar())
    val estado: StateFlow<EstadoNevera> = _estado.asStateFlow()

    @Synchronized
    private fun cargar(): EstadoNevera {
        if (!archivo.exists()) return EstadoNevera()
        return try {
            json.decodeFromString<EstadoNevera>(archivo.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            // Si el archivo se ha dañado, se guarda una copia para diagnóstico y se empieza de cero.
            try {
                archivo.copyTo(File(context.filesDir, "nevera.json.corrupto"), overwrite = true)
            } catch (_: Exception) {
            }
            EstadoNevera()
        }
    }

    @Synchronized
    private fun persistir(nuevo: EstadoNevera) {
        val texto = json.encodeToString(nuevo)
        val temporal = File(context.filesDir, "nevera.json.tmp")
        temporal.writeText(texto, Charsets.UTF_8)
        if (!temporal.renameTo(archivo)) {
            archivo.writeText(texto, Charsets.UTF_8)
            temporal.delete()
        }
        _estado.value = nuevo
    }

    fun obtener(id: String): Alimento? = _estado.value.alimentos.firstOrNull { it.id == id }

    /** Archivo de foto (dentro de filesDir/fotos) para un nombre de foto dado. */
    fun archivoFoto(nombre: String?): File? = nombre?.let { File(carpetaFotos, it) }

    fun directorioFotos(): File = carpetaFotos

    @Synchronized
    fun guardarAlimento(alimento: Alimento) {
        val actual = _estado.value
        val existe = actual.alimentos.any { it.id == alimento.id }
        val lista = if (existe) {
            actual.alimentos.map { if (it.id == alimento.id) alimento else it }
        } else {
            actual.alimentos + alimento
        }
        persistir(actual.copy(alimentos = lista))
        PlanificadorAvisos.revisarAhora(context)
    }

    @Synchronized
    fun actualizarAlimento(id: String, transformar: (Alimento) -> Alimento) {
        val actual = _estado.value
        var cambiado = false
        val lista = actual.alimentos.map {
            if (it.id == id) {
                cambiado = true
                transformar(it)
            } else {
                it
            }
        }
        if (!cambiado) return
        persistir(actual.copy(alimentos = lista))
        PlanificadorAvisos.revisarAhora(context)
    }

    /** Guarda la información interpretada de ChatGPT y reinicia el aviso para la nueva fecha estimada. */
    fun guardarInfo(id: String, info: InfoChatGPT) {
        actualizarAlimento(id) { it.copy(info = info, ultimoAviso = null) }
    }

    @Synchronized
    fun eliminarAlimento(id: String) {
        val actual = _estado.value
        val alimento = actual.alimentos.firstOrNull { it.id == id } ?: return
        archivoFoto(alimento.foto)?.delete()
        Notificaciones.cancelarAviso(context, id)
        persistir(actual.copy(alimentos = actual.alimentos.filterNot { it.id == id }))
        PlanificadorAvisos.revisarAhora(context)
    }

    @Synchronized
    fun actualizarAjustes(ajustes: Ajustes) {
        val actual = _estado.value
        persistir(actual.copy(ajustes = ajustes))
        PlanificadorAvisos.aplicarAjustes(context, ajustes)
    }

    /** Borra todos los alimentos, sus fotos y sus avisos, pero conserva los ajustes. */
    @Synchronized
    fun borrarTodo() {
        val actual = _estado.value
        carpetaFotos.listFiles()?.forEach { it.delete() }
        persistir(EstadoNevera(alimentos = emptyList(), ajustes = actual.ajustes))
        Notificaciones.cancelarTodas(context)
        PlanificadorAvisos.revisarAhora(context)
    }

    /**
     * Revisa qué alimentos caducan dentro del margen configurado (1 o 2 días, hoy incluido)
     * y lanza como máximo un aviso por alimento y día.
     */
    @Synchronized
    fun revisarAvisos() {
        val actual = _estado.value
        val ajustes = actual.ajustes
        if (!ajustes.avisosActivados) return
        if (!Notificaciones.puedeNotificar(context)) return

        val hoy = LocalDate.now()
        val hoyIso = hoy.toString()
        val margen = ajustes.diasAviso.coerceIn(1, 2).toLong()
        var cambios = false

        val actualizados = actual.alimentos.map { alimento ->
            val caducidad = alimento.caducidad(hoy)
            if (caducidad != null && caducidad.diasRestantes in 0..margen && alimento.ultimoAviso != hoyIso) {
                Notificaciones.mostrarAvisoCaducidad(context, alimento, caducidad)
                cambios = true
                alimento.copy(ultimoAviso = hoyIso)
            } else {
                alimento
            }
        }
        if (cambios) persistir(actual.copy(alimentos = actualizados))
    }
}
