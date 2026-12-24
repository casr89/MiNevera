package com.minevera.app

import com.minevera.app.data.Alimento
import com.minevera.app.data.PromptChatGPT
import com.minevera.app.data.RespuestaChatGPTParser
import com.minevera.app.data.ResultadoParseo
import com.minevera.app.data.TipoAlimento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RespuestaChatGPTParserTest {

    private fun parsearOk(texto: String) = RespuestaChatGPTParser.parsear(texto, LocalDate.of(2026, 12, 23)) as ResultadoParseo.Ok

    @Test
    fun `respuesta ideal con marcas se interpreta correctamente`() {
        val respuesta = """
            ${PromptChatGPT.MARCA_INICIO}
            {
              "duracion": "5-7 días en la nevera",
              "dias_estimados": 5,
              "consideraciones": "Mantener bien cerrado y lejos de la puerta.",
              "aprovechamiento": ["Con fruta", "En batidos", "En salsa"],
              "alertas": ["Consumir antes de que huela ácido"]
            }
            ${PromptChatGPT.MARCA_FIN}
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals("5-7 días en la nevera", info.duracion)
        assertEquals(5, info.diasEstimados)
        assertEquals("Mantener bien cerrado y lejos de la puerta.", info.consideraciones)
        assertEquals(listOf("Con fruta", "En batidos", "En salsa"), info.aprovechamiento)
        assertEquals(listOf("Consumir antes de que huela ácido"), info.alertas)
        assertEquals("2026-12-23", info.fechaConsulta)
    }

    @Test
    fun `respuesta dentro de bloque markdown y con texto alrededor`() {
        val respuesta = """
            ¡Claro! Aquí tienes la información:

            ```json
            {
              "duracion": "3 días",
              "dias_estimados": 3,
              "consideraciones": "En un recipiente hermético.",
              "aprovechamiento": ["En tostadas", "Con miel"],
              "alertas": []
            }
            ```

            Espero que te sirva.
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals(3, info.diasEstimados)
        assertEquals(listOf("En tostadas", "Con miel"), info.aprovechamiento)
        assertTrue(info.alertas.isEmpty())
    }

    @Test
    fun `texto con llaves antes y despues del json`() {
        val respuesta = """
            Nota {importante}: el alimento es {casero}.
            {"duracion": "4 días", "dias_estimados": 4, "consideraciones": "Tapado.", "aprovechamiento": ["Solo", "Con café"]}
            Fin {de la respuesta}.
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals("4 días", info.duracion)
        assertEquals(listOf("Solo", "Con café"), info.aprovechamiento)
    }

    @Test
    fun `acepta listas como texto con vinetas`() {
        val respuesta = """
            ===MINAVERA_JSON===
            {
              "duracion": "2-3 días",
              "consideraciones": "Guardar tapado.",
              "aprovechamiento": "- En ensalada\n- En sopa\n- Gratinado",
              "alertas": "No recalentar más de una vez"
            }
            ===FIN_MINAVERA_JSON===
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals(listOf("En ensalada", "En sopa", "Gratinado"), info.aprovechamiento)
        assertEquals(listOf("No recalentar más de una vez"), info.alertas)
        // Sin dias_estimados: se deduce el primer número de "2-3 días".
        assertEquals(2, info.diasEstimados)
    }

    @Test
    fun `dias estimados como texto o null`() {
        val comoTexto = parsearOk(
            """{"duracion":"Una semana","dias_estimados":"7 días","consideraciones":"x","aprovechamiento":[]}"""
        ).info
        assertEquals(7, comoTexto.diasEstimados)

        val nulo = parsearOk(
            """{"duracion":"Depende","dias_estimados":null,"consideraciones":"x","aprovechamiento":[]}"""
        ).info
        assertNull(nulo.diasEstimados)
    }

    @Test
    fun `infiere dias de semanas y meses`() {
        val semanas = parsearOk(
            """{"duracion":"Aguanta 2 semanas en la nevera","consideraciones":"x","aprovechamiento":[]}"""
        ).info
        assertEquals(14, semanas.diasEstimados)

        val meses = parsearOk(
            """{"duracion":"Hasta 3 meses","consideraciones":"x","aprovechamiento":[]}"""
        ).info
        assertEquals(90, meses.diasEstimados)
    }

    @Test
    fun `acepta claves en ingles y con acentos`() {
        val respuesta = """
            {
              "duración": "5 días",
              "estimated_days": 5,
              "considerations": "Keep closed.",
              "pairings": ["Pasta", "Ensalada"],
              "warnings": ["Contains dairy"]
            }
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals("5 días", info.duracion)
        assertEquals(5, info.diasEstimados)
        assertEquals("Keep closed.", info.consideraciones)
        assertEquals(listOf("Pasta", "Ensalada"), info.aprovechamiento)
        assertEquals(listOf("Contains dairy"), info.alertas)
    }

    @Test
    fun `desenvuelve respuestas anidadas y duracion como objeto`() {
        val respuesta = """
            {
              "respuesta": {
                "duracion": {"texto": "4 días", "dias": 4},
                "consideraciones": "En la parte de abajo de la nevera.",
                "aprovechamiento": ["Idea A", "Idea B"]
              }
            }
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals("4 días", info.duracion)
        assertEquals(4, info.diasEstimados)
        assertEquals(listOf("Idea A", "Idea B"), info.aprovechamiento)
    }

    @Test
    fun `tolera comas finales y comillas tipograficas`() {
        val respuesta = """
            {
              “duracion”: “5 días”,
              “dias_estimados”: 5,
              “consideraciones”: “Bien tapado.”,
              “aprovechamiento”: [“Idea 1”, “Idea 2”],
            }
        """.trimIndent()

        val info = parsearOk(respuesta).info
        assertEquals(5, info.diasEstimados)
        assertEquals(listOf("Idea 1", "Idea 2"), info.aprovechamiento)
    }

    @Test
    fun `texto sin json devuelve error explicativo`() {
        val resultado = RespuestaChatGPTParser.parsear("Lo siento, no puedo ayudarte con eso.")
        assertTrue(resultado is ResultadoParseo.Error)
        assertTrue((resultado as ResultadoParseo.Error).mensaje.contains("JSON"))
    }

    @Test
    fun `json incompleto devuelve error`() {
        val resultado = RespuestaChatGPTParser.parsear(
            """===MINAVERA_JSON===
               {"duracion": "5 días", "consideraciones": "sin cerrar"
            """.trimIndent()
        )
        assertTrue(resultado is ResultadoParseo.Error)
    }

    @Test
    fun `json valido sin campos esperados devuelve error`() {
        val resultado = RespuestaChatGPTParser.parsear("""{"foo": "bar", "baz": 1}""")
        assertTrue(resultado is ResultadoParseo.Error)
        assertTrue((resultado as ResultadoParseo.Error).mensaje.contains("no contiene los campos"))
    }

    @Test
    fun `el prompt incluye los datos rellenados y omite los vacios`() {
        val alimento = Alimento(
            id = "1",
            nombre = "Yogur natural",
            tipo = TipoAlimento.LACTEOS,
            abierto = true,
            cocinado = null,
            fechaCaducidad = "2026-12-30",
            descripcion = "Marca blanca"
        )
        val prompt = PromptChatGPT.construir(alimento, LocalDate.of(2026, 12, 23))

        assertTrue(prompt.contains("Nombre: Yogur natural"))
        assertTrue(prompt.contains("Tipo: Lácteos"))
        assertTrue(prompt.contains("Estado: abierto"))
        assertTrue(prompt.contains("Fecha de caducidad: 30 de diciembre de 2026"))
        assertTrue(prompt.contains("Descripción extra: Marca blanca"))
        assertTrue(!prompt.contains("Cocinado:"))
        assertTrue(prompt.contains(PromptChatGPT.MARCA_INICIO))
        assertTrue(prompt.contains(PromptChatGPT.MARCA_FIN))
        assertTrue(prompt.contains("Fecha de hoy: 23 de diciembre de 2026"))
    }

    @Test
    fun `respuesta vacia devuelve error`() {
        val resultado = RespuestaChatGPTParser.parsear("   ")
        assertNotNull(resultado)
        assertTrue(resultado is ResultadoParseo.Error)
    }
}
