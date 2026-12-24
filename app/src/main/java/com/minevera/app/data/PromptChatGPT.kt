package com.minevera.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Construye el prompt que el usuario copia y envía manualmente a ChatGPT.
 * El formato de respuesta está pensado para que la app pueda interpretarlo con facilidad.
 */
object PromptChatGPT {
    const val MARCA_INICIO = "===MINAVERA_JSON==="
    const val MARCA_FIN = "===FIN_MINAVERA_JSON==="

    fun construir(alimento: Alimento, hoy: LocalDate = LocalDate.now()): String = buildString {
        appendLine(
            "Actúa como nutricionista y experto en conservación de alimentos. " +
                "Voy a guardar un alimento en la nevera (a unos 4 °C) y necesito saber cuánto dura, " +
                "qué consideraciones hay que tener y con qué puedo aprovecharlo."
        )
        appendLine()
        appendLine("Datos del alimento:")
        appendLine("- Nombre: ${alimento.nombre}")
        alimento.tipo?.let { appendLine("- Tipo: ${it.etiqueta}") }
        alimento.abierto?.let { appendLine("- Estado: ${if (it) "abierto" else "cerrado"}") }
        alimento.cocinado?.let { appendLine("- Cocinado: ${if (it) "sí" else "no (crudo)"}") }
        alimento.fechaCaducidad?.let { appendLine("- Fecha de caducidad: ${formatearFechaIsoLarga(it)}") }
        alimento.descripcion?.trim()?.takeIf { it.isNotEmpty() }?.let { appendLine("- Descripción extra: $it") }
        appendLine("- Fecha de hoy: ${formatearFechaLarga(hoy)}")
        appendLine("(Los datos que no aparecen no se conocen; no los inventes.)")
        appendLine()
        appendLine(
            "Respóndeme ÚNICAMENTE con un bloque JSON válido, sin texto antes ni después, " +
                "con exactamente esta estructura:"
        )
        appendLine(MARCA_INICIO)
        appendLine("{")
        appendLine("  \"duracion\": \"Cuánto tiempo dura en la nevera en estas condiciones (texto breve, por ejemplo: 5-7 días).\",")
        appendLine("  \"dias_estimados\": 5,")
        appendLine("  \"consideraciones\": \"Consideraciones de conservación y seguridad (2-4 frases).\",")
        appendLine("  \"aprovechamiento\": [\"Idea 1 para aprovecharlo o con qué combinarlo\", \"Idea 2\", \"Idea 3\"],")
        appendLine("  \"alertas\": [\"Aviso importante si existe (por ejemplo: alérgenos, no recalentar, señales de que está malo)\"]")
        appendLine("}")
        appendLine(MARCA_FIN)
        appendLine()
        appendLine("Reglas:")
        appendLine("- \"dias_estimados\" debe ser un número entero de días que dura en la nevera en las condiciones indicadas, o null si no aplica.")
        appendLine("- \"aprovechamiento\" debe tener entre 2 y 4 ideas concretas; \"alertas\" puede ser una lista vacía [].")
        appendLine("- No uses markdown, comentarios ni texto fuera del bloque JSON.")
    }
}

sealed interface ResultadoParseo {
    data class Ok(val info: InfoChatGPT) : ResultadoParseo
    data class Error(val mensaje: String) : ResultadoParseo
}

/**
 * Intérprete tolerante de la respuesta de ChatGPT.
 *
 * Acepta la respuesta con las marcas ===MINAVERA_JSON=== / ===FIN_MINAVERA_JSON===, dentro de un
 * bloque markdown, o simplemente un objeto JSON rodeado de texto. También acepta claves en
 * inglés, listas escritas como texto con viñetas y "dias_estimados" como número o texto.
 */
object RespuestaChatGPTParser {

    private const val MSG_VACIO = "Pega primero la respuesta que te ha dado ChatGPT."
    private const val MSG_SIN_JSON =
        "No he encontrado ningún bloque JSON en la respuesta. Copia la respuesta completa de ChatGPT " +
            "(con ${PromptChatGPT.MARCA_INICIO} y ${PromptChatGPT.MARCA_FIN}) o pídele que responda solo con el bloque JSON."
    private const val MSG_JSON_INVALIDO =
        "He encontrado llaves de JSON, pero no he podido leerlo (¿está la respuesta cortada?). " +
            "Copia la respuesta completa o pide a ChatGPT que la repita solo con el bloque JSON."
    private const val MSG_NO_RECONOCIDO =
        "He encontrado un JSON, pero no contiene los campos que espera MiNevera " +
            "(duracion, dias_estimados, consideraciones, aprovechamiento, alertas). " +
            "Pídele a ChatGPT que responda siguiendo el formato exacto del prompt."

    private const val MAX_ITEMS = 8
    private const val MAX_DIAS = 3650

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val regexCerca = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
    private val regexComaFinal = Regex(",(\\s*[}\\]])")
    private val regexDiasEnTexto = Regex(
        "(\\d+(?:[.,]\\d+)?)\\s*(?:-|–|—|a|o)?\\s*(?:\\d+(?:[.,]\\d+)?)?\\s*(d[ií]as?|semanas?|meses?|horas?)",
        RegexOption.IGNORE_CASE
    )

    private val clavesDuracion = setOf(
        "duracion", "duration", "tiempo", "tiempo_nevera", "tiempo_en_nevera",
        "cuanto_dura", "cuanto_tiempo_dura", "cuanto_tiempo_dura_en_la_nevera", "dura"
    )
    private val clavesDias = setOf(
        "dias_estimados", "dias", "dias_en_nevera", "dias_nevera", "dias_duracion",
        "dias_de_duracion", "estimated_days", "days", "dias_estimados_en_nevera"
    )
    private val clavesConsideraciones = setOf(
        "consideraciones", "recomendaciones", "consejos", "conservacion", "cuidados",
        "consideraciones_conservacion", "considerations", "notes", "notas"
    )
    private val clavesAprovechamiento = setOf(
        "aprovechamiento", "aprovechamiento_ideas", "ideas", "ideas_aprovechamiento", "usos",
        "con_que_aprovechar", "con_que_aprovecharlo", "con_que_combinar", "como_aprovecharlo",
        "pairings", "uses", "sugerencias"
    )
    private val clavesAlertas = setOf(
        "alertas", "avisos", "advertencias", "precauciones", "alerts", "warnings"
    )

    fun parsear(texto: String, fechaConsulta: LocalDate = LocalDate.now()): ResultadoParseo {
        val limpio = texto.replace("\uFEFF", "").trim()
        if (limpio.isEmpty()) return ResultadoParseo.Error(MSG_VACIO)

        val candidatos = extraerCandidatos(limpio)
        if (candidatos.isEmpty()) return ResultadoParseo.Error(MSG_SIN_JSON)

        var algunObjeto = false
        for (candidato in candidatos) {
            val obj = parsearObjeto(candidato) ?: continue
            algunObjeto = true
            val info = convertir(obj, fechaConsulta) ?: continue
            return ResultadoParseo.Ok(info)
        }
        return ResultadoParseo.Error(if (algunObjeto) MSG_NO_RECONOCIDO else MSG_JSON_INVALIDO)
    }

    // ---------------------------------------------------------------------------------------
    // Extracción de candidatos
    // ---------------------------------------------------------------------------------------

    private fun extraerCandidatos(texto: String): List<String> {
        val lista = LinkedHashSet<String>()

        // 1) Entre las marcas que pide el prompt.
        var desde = 0
        while (true) {
            val ini = texto.indexOf(PromptChatGPT.MARCA_INICIO, desde)
            if (ini < 0) break
            val fin = texto.indexOf(PromptChatGPT.MARCA_FIN, ini + PromptChatGPT.MARCA_INICIO.length)
            val contenido = if (fin < 0) {
                texto.substring(ini + PromptChatGPT.MARCA_INICIO.length).trim()
            } else {
                texto.substring(ini + PromptChatGPT.MARCA_INICIO.length, fin).trim()
            }
            if (contenido.isNotEmpty()) lista.add(contenido)
            if (fin < 0) break
            desde = fin + PromptChatGPT.MARCA_FIN.length
        }

        // 2) Bloques de código markdown.
        regexCerca.findAll(texto).forEach { m ->
            m.groupValues[1].trim().takeIf { it.isNotEmpty() }?.let(lista::add)
        }

        // 3) Cualquier objeto {...} equilibrado que aparezca en el texto (ignora llaves dentro
        //    de cadenas). Se prueban todos los inicios posibles para tolerar texto con llaves
        //    antes o después del JSON, p. ej. "Nota {importante}: {...} Fin {de la respuesta}".
        var i = texto.indexOf('{')
        while (i >= 0) {
            recortarObjetoEquilibrado(texto, i)?.let(lista::add)
            i = texto.indexOf('{', i + 1)
        }
        val primero = texto.indexOf('{')
        val ultimo = texto.lastIndexOf('}')
        if (primero >= 0 && ultimo > primero) lista.add(texto.substring(primero, ultimo + 1))

        // 4) El texto completo, si ya es directamente un objeto.
        if (texto.startsWith("{")) lista.add(texto)

        return lista.toList()
    }

    private fun recortarObjetoEquilibrado(texto: String, inicio: Int): String? {
        var profundidad = 0
        var enCadena = false
        var escape = false
        for (i in inicio until texto.length) {
            val c = texto[i]
            if (enCadena) {
                when {
                    escape -> escape = false
                    c == '\\' -> escape = true
                    c == '"' -> enCadena = false
                }
                continue
            }
            when (c) {
                '"' -> enCadena = true
                '{' -> profundidad++
                '}' -> {
                    profundidad--
                    if (profundidad == 0) return texto.substring(inicio, i + 1)
                }
            }
        }
        return null
    }

    private fun parsearObjeto(candidato: String): JsonObject? {
        val inicio = candidato.indexOf('{')
        val fin = candidato.lastIndexOf('}')
        if (inicio < 0 || fin <= inicio) return null
        val crudo = candidato.substring(inicio, fin + 1).trim()
        val sinComasFinales = crudo.replace(regexComaFinal, "$1")
        val comillasDobles = crudo.replace('“', '"').replace('”', '"').replace('„', '"')
        val comillasDoblesYSimples = comillasDobles.replace('‘', '\'').replace('’', '\'')
        val todoComillasDobles = comillasDobles.replace('‘', '"').replace('’', '"')
        val variantes = listOf(
            crudo,
            sinComasFinales,
            comillasDoblesYSimples,
            comillasDoblesYSimples.replace(regexComaFinal, "$1"),
            todoComillasDobles,
            todoComillasDobles.replace(regexComaFinal, "$1")
        )
        for (variante in variantes) {
            try {
                val elemento = json.parseToJsonElement(variante)
                if (elemento is JsonObject) return elemento
            } catch (_: Exception) {
                // Probar la siguiente variante.
            }
        }
        return null
    }

    // ---------------------------------------------------------------------------------------
    // Conversión a InfoChatGPT
    // ---------------------------------------------------------------------------------------

    private fun normalizarClave(clave: String): String {
        val sinAcentos = Normalizer.normalize(clave.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return sinAcentos.replace(Regex("[^a-z0-9]+"), "_").trim('_')
    }

    private fun normalizarMapa(obj: JsonObject): Map<String, JsonElement> =
        obj.entries.associate { (k, v) -> normalizarClave(k) to v }

    private fun buscar(
        mapa: Map<String, JsonElement>,
        claves: Set<String>,
        prefijos: List<String> = emptyList()
    ): JsonElement? {
        claves.firstNotNullOfOrNull { mapa[it] }?.let { return it }
        if (prefijos.isEmpty()) return null
        return mapa.entries.firstOrNull { (k, _) -> prefijos.any { k.startsWith(it) } }?.value
    }

    private fun convertir(obj: JsonObject, fechaConsulta: LocalDate, profundidad: Int = 0): InfoChatGPT? {
        var mapa = normalizarMapa(obj)

        // Si ChatGPT envuelve la respuesta en otro objeto ({"respuesta": {...}}), desenvolverlo.
        if (profundidad < 3 && mapa.keys.none { it in clavesDuracion || it in clavesDias || it in clavesConsideraciones || it in clavesAprovechamiento || it in clavesAlertas }) {
            val envoltorio = mapa.entries.firstOrNull { (_, v) -> v is JsonObject }?.value as? JsonObject
            if (envoltorio != null) {
                convertir(envoltorio, fechaConsulta, profundidad + 1)?.let { return it }
            }
            // Claves con prefijos (p. ej. "duracion_en_nevera").
            if (mapa.keys.none { k -> listOf("duracion", "dias", "consideracion", "consejo", "recomendacion", "aprovechamiento", "idea", "alerta", "aviso", "duration", "days").any { k.startsWith(it) } }) {
                return null
            }
        }
        mapa = normalizarMapa(obj)

        val elemDuracion = buscar(mapa, clavesDuracion, listOf("duracion", "duration", "cuanto_dura", "tiempo_nevera", "tiempo_en_nevera"))
        val elemDias = buscar(mapa, clavesDias, listOf("dias", "days"))
            ?: (elemDuracion as? JsonObject)?.let { interno ->
                buscar(normalizarMapa(interno), clavesDias, listOf("dias", "days"))
            }
        val elemConsideraciones = buscar(mapa, clavesConsideraciones, listOf("consideracion", "consejo", "recomendacion", "conservacion", "cuidado", "consideration", "note"))
        val elemAprovechamiento = buscar(mapa, clavesAprovechamiento, listOf("aprovechamiento", "idea", "uso", "con_que", "como_aprovechar", "pairing", "sugerencia"))
        val elemAlertas = buscar(mapa, clavesAlertas, listOf("alerta", "aviso", "advertencia", "precaucion", "warning"))

        val duracion = textoDe(elemDuracion).take(800)
        val consideraciones = textoDe(elemConsideraciones).take(4000)
        val aprovechamiento = listaDe(elemAprovechamiento)
        val alertas = listaDe(elemAlertas)
        val dias = diaDe(elemDias) ?: inferirDias(duracion)

        if (duracion.isBlank() && consideraciones.isBlank() && aprovechamiento.isEmpty() && alertas.isEmpty()) {
            return null
        }

        return InfoChatGPT(
            duracion = duracion,
            diasEstimados = dias,
            consideraciones = consideraciones,
            aprovechamiento = aprovechamiento,
            alertas = alertas,
            fechaConsulta = fechaConsulta.toString()
        )
    }

    private fun textoDe(elemento: JsonElement?, profundidad: Int = 0): String {
        if (elemento == null || elemento is JsonNull) return ""
        if (profundidad > 4) return ""
        return when (elemento) {
            is JsonPrimitive -> elemento.contentOrNull.orEmpty().trim()
            is JsonArray -> elemento
                .mapNotNull { textoDe(it, profundidad + 1).takeIf(String::isNotBlank) }
                .joinToString("\n")
            is JsonObject -> {
                val m = normalizarMapa(elemento)
                listOf("texto", "descripcion", "resumen", "valor", "value", "text", "contenido", "detalle")
                    .firstNotNullOfOrNull { m[it]?.let { v -> textoDe(v, profundidad + 1).takeIf(String::isNotBlank) } }
                    ?: elemento.values
                        .mapNotNull { textoDe(it, profundidad + 1).takeIf(String::isNotBlank) }
                        .joinToString("\n")
            }
            else -> ""
        }
    }

    private fun listaDe(elemento: JsonElement?, profundidad: Int = 0): List<String> {
        if (elemento == null || elemento is JsonNull || profundidad > 4) return emptyList()
        val bruto: List<String> = when (elemento) {
            is JsonArray -> elemento.flatMap { item ->
                when (item) {
                    is JsonPrimitive -> dividirEnLineas(item.contentOrNull.orEmpty())
                    else -> listOf(textoDe(item, profundidad + 1))
                }
            }
            is JsonPrimitive -> dividirEnLineas(elemento.contentOrNull.orEmpty())
            is JsonObject -> elemento.values.flatMap { listaDe(it, profundidad + 1) }
            else -> emptyList()
        }
        return bruto
            .map(::limpiarItem)
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_ITEMS)
    }

    private fun dividirEnLineas(texto: String): List<String> {
        val lineas = texto.split(Regex("\\r?\\n")).flatMap { linea ->
            // Si una misma línea trae varias Ideas separadas por ";", dividirlas.
            if (linea.count { it == ';' } >= 1) linea.split(';') else listOf(linea)
        }
        return lineas
    }

    private fun limpiarItem(texto: String): String {
        val sinVineta = texto.trim().replace(Regex("^\\s*(?:[-*•·–—]|\\d+[.)])\\s*"), "")
        return sinVineta.trim().trim('"', '“', '”').take(600)
    }

    private fun diaDe(elemento: JsonElement?): Int? {
        if (elemento == null || elemento is JsonNull) return null
        return when (elemento) {
            is JsonPrimitive -> {
                val texto = elemento.contentOrNull?.trim().orEmpty()
                if (texto.isEmpty()) return null
                val numero = Regex("[-+]?\\d+(?:[.,]\\d+)?").find(texto)?.value?.replace(',', '.')?.toDoubleOrNull()
                    ?: return null
                normalizarDias(numero)
            }
            is JsonObject -> {
                val m = normalizarMapa(elemento)
                diaDe(m["dias"] ?: m["dias_estimados"] ?: m["days"] ?: m["valor"] ?: m["value"] ?: m["numero"])
            }
            else -> null
        }
    }

    private fun normalizarDias(valor: Double): Int? {
        if (valor.isNaN() || valor.isInfinite() || valor < 0) return null
        return valor.roundToInt().coerceIn(0, MAX_DIAS)
    }

    /** Si ChatGPT no da "dias_estimados", intenta deducirlo de textos como "5-7 días" o "2 semanas". */
    internal fun inferirDias(texto: String): Int? {
        val m = regexDiasEnTexto.find(texto) ?: return null
        val cantidad = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val unidad = m.groupValues[2].lowercase(Locale.ROOT)
        val dias = when {
            unidad.startsWith("hora") -> if (cantidad > 0) 1.0 else 0.0
            unidad.startsWith("semana") -> cantidad * 7.0
            unidad.startsWith("mes") -> cantidad * 30.0
            else -> cantidad
        }
        if (dias.isNaN() || dias < 0) return null
        return dias.roundToInt().coerceIn(0, MAX_DIAS)
    }
}
