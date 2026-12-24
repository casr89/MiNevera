package com.minevera.app.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Tipos de alimento disponibles en la app. El color se usa como fondo del cuadradito cuando no hay foto. */
@Serializable
enum class TipoAlimento(val etiqueta: String, val emoji: String, val color: Long) {
    LACTEOS("Lácteos", "🥛", 0xFF4A93C4),
    CARNES("Carnes y embutidos", "🍖", 0xFFC0645F),
    PESCADOS("Pescados y mariscos", "🐟", 0xFF3F9EA6),
    HUEVOS("Huevos", "🥚", 0xFFC9A24E),
    FRUTAS("Frutas", "🍎", 0xFFC95F6B),
    VERDURAS("Verduras y hortalizas", "🥬", 0xFF4F9E68),
    PAN("Pan y bollería", "🥖", 0xFFB88A4E),
    CONSERVAS("Conservas y salsas", "🥫", 0xFFA4674F),
    BEBIDAS("Bebidas", "🥤", 0xFF4F7FC9),
    PREPARADOS("Platos preparados", "🍲", 0xFFC27C43),
    CONGELADOS("Congelados", "🧊", 0xFF5AA6D6),
    OTROS("Otros", "🍽️", 0xFF7D829E)
}

/**
 * Información interpretada de la respuesta de ChatGPT.
 * [diasEstimados] es la duración estimada en la nevera y se usa para calcular una fecha
 * de consumo orientativa cuando el usuario no indicó fecha de caducidad.
 */
@Serializable
data class InfoChatGPT(
    val duracion: String = "",
    val diasEstimados: Int? = null,
    val consideraciones: String = "",
    val aprovechamiento: List<String> = emptyList(),
    val alertas: List<String> = emptyList(),
    val fechaConsulta: String = ""
)

@Serializable
data class Alimento(
    val id: String,
    val nombre: String,
    val tipo: TipoAlimento? = null,
    /** true = abierto, false = cerrado, null = sin especificar. */
    val abierto: Boolean? = null,
    /** true = cocinado, false = crudo, null = sin especificar. */
    val cocinado: Boolean? = null,
    /** Fecha de caducidad en formato ISO (yyyy-MM-dd) o null si no se indicó. */
    val fechaCaducidad: String? = null,
    val descripcion: String? = null,
    /** Nombre del archivo de foto dentro de filesDir/fotos, o null si no tiene foto. */
    val foto: String? = null,
    val fechaAnadido: String = LocalDate.now().toString(),
    val info: InfoChatGPT? = null,
    /** Último día (ISO) en que se mostró una notificación de caducidad para este alimento. */
    val ultimoAviso: String? = null
)

@Serializable
data class Ajustes(
    val avisosActivados: Boolean = true,
    /** Días de antelación del aviso: 1 o 2. */
    val diasAviso: Int = 2
)

@Serializable
data class EstadoNevera(
    val alimentos: List<Alimento> = emptyList(),
    val ajustes: Ajustes = Ajustes()
)

/** De dónde sale la fecha que se usa para los avisos de caducidad. */
enum class OrigenFecha { MANUAL, ESTIMADA }

data class Caducidad(
    val fecha: LocalDate,
    val origen: OrigenFecha,
    val diasRestantes: Long
)

fun parsearFecha(iso: String?): LocalDate? = try {
    if (iso.isNullOrBlank()) null else LocalDate.parse(iso)
} catch (_: Exception) {
    null
}

/**
 * Fecha de referencia para los avisos: la caducidad indicada por el usuario o,
 * si no la hay, la estimada por ChatGPT a partir de los días que dura en la nevera.
 */
fun Alimento.caducidad(hoy: LocalDate = LocalDate.now()): Caducidad? {
    parsearFecha(fechaCaducidad)?.let {
        return Caducidad(it, OrigenFecha.MANUAL, ChronoUnit.DAYS.between(hoy, it))
    }
    val dias = info?.diasEstimados ?: return null
    val base = parsearFecha(fechaAnadido) ?: return null
    val fecha = base.plusDays(dias.toLong())
    return Caducidad(fecha, OrigenFecha.ESTIMADA, ChronoUnit.DAYS.between(hoy, fecha))
}

/** Orden de la nevera: primero lo que antes caduca; lo que no tiene fecha, al final. */
fun List<Alimento>.ordenadosParaNevera(hoy: LocalDate = LocalDate.now()): List<Alimento> =
    sortedWith(
        compareBy<Alimento> { it.caducidad(hoy)?.diasRestantes ?: Long.MAX_VALUE }
            .thenByDescending { it.fechaAnadido }
            .thenBy { it.nombre.lowercase(Locale.forLanguageTag("es-ES")) }
    )

private val LOCALE_ES: Locale = Locale.forLanguageTag("es-ES")
private val FORMATO_CORTO = DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE_ES)
private val FORMATO_LARGO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", LOCALE_ES)

fun formatearFechaCorta(fecha: LocalDate): String = fecha.format(FORMATO_CORTO)
fun formatearFechaLarga(fecha: LocalDate): String = fecha.format(FORMATO_LARGO)
fun formatearFechaIsoCorta(iso: String?): String = parsearFecha(iso)?.let(::formatearFechaCorta) ?: "—"
fun formatearFechaIsoLarga(iso: String?): String = parsearFecha(iso)?.let(::formatearFechaLarga) ?: "—"

fun textoDiasRestantes(dias: Long): String = when {
    dias < -1 -> "Caducado hace ${-dias} días"
    dias == -1L -> "Caducado hace 1 día"
    dias == 0L -> "Caduca hoy"
    dias == 1L -> "Caduca mañana"
    else -> "Caduca en $dias días"
}

fun textoDiasCorto(dias: Long): String = when {
    dias < 0 -> "Caducado"
    dias == 0L -> "Hoy"
    dias == 1L -> "Mañana"
    else -> "$dias d"
}
