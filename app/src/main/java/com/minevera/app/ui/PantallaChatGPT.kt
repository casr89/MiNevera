package com.minevera.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minevera.app.data.Alimento
import com.minevera.app.data.PromptChatGPT
import com.minevera.app.data.Repositorio
import com.minevera.app.data.RespuestaChatGPTParser
import com.minevera.app.data.ResultadoParseo
import com.minevera.app.data.TipoAlimento
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pantalla que guía al usuario para obtener la información con ChatGPT:
 * 1) copiar/compartir el prompt, 2) pegar la respuesta y 3) interpretarla y guardarla.
 */
@Composable
fun PantallaChatGPT(
    alimento: Alimento,
    esNuevo: Boolean,
    repositorio: Repositorio,
    onCerrar: () -> Unit,
    onInfoGuardada: () -> Unit
) {
    val context = LocalContext.current
    val prompt = remember(alimento) { PromptChatGPT.construir(alimento) }

    var respuesta by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun copiar(texto: String): Boolean {
        return try {
            val gestor = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            gestor.setPrimaryClip(ClipData.newPlainText("Prompt MiNevera", texto))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun compartir(texto: String) {
        try {
            val envio = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Consulta para ChatGPT: ${alimento.nombre}")
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            context.startActivity(Intent.createChooser(envio, "Compartir prompt con…"))
        } catch (_: Exception) {
            Toast.makeText(context, "No se ha podido abrir el menú para compartir", Toast.LENGTH_SHORT).show()
        }
    }

    fun copiarYAbrirChatGPT() {
        copiar(prompt)
        // 1) Si la app de ChatGPT está instalada, abrirla (el prompt queda en el portapapeles).
        val appChatGPT = context.packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
        if (appChatGPT != null) {
            try {
                appChatGPT.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(appChatGPT)
                Toast.makeText(context, "Prompt copiado: pégalo en ChatGPT", Toast.LENGTH_LONG).show()
                return
            } catch (_: Exception) {
                // Probar con el navegador.
            }
        }
        // 2) Navegador con el prompt precargado en la URL.
        try {
            val codificado = URLEncoder.encode(prompt, StandardCharsets.UTF_8.name())
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/?q=$codificado"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(web)
            Toast.makeText(context, "Prompt copiado por si no se rellena solo", Toast.LENGTH_LONG).show()
            return
        } catch (_: Exception) {
            // Probar con el menú de compartir.
        }
        // 3) Menú de compartir como último recurso.
        compartir(prompt)
    }

    fun interpretarRespuesta() {
        when (val resultado = RespuestaChatGPTParser.parsear(respuesta)) {
            is ResultadoParseo.Ok -> {
                repositorio.guardarInfo(alimento.id, resultado.info)
                onInfoGuardada()
            }
            is ResultadoParseo.Error -> error = resultado.mensaje
        }
    }

    FondoNevera {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior(titulo = "Información con ChatGPT", onVolver = onCerrar)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 28.dp)
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Resumen del alimento
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    val tipo = alimento.tipo ?: TipoAlimento.OTROS
                    val colorBase = Color(tipo.color)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(lerp(colorBase, Color.White, 0.10f), lerp(colorBase, Color(0xFF04101A), 0.6f))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tipo.emoji, fontSize = 23.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(alimento.nombre, color = TextoPrincipal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (esNuevo) "Guardado en tu nevera. Ahora, pide su información a ChatGPT." else "Consulta de conservación para este alimento",
                            color = TextoSecundario,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                if (esNuevo) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = VerdeOk.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, VerdeOk.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VerdeOk, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "«${alimento.nombre}» ya está en la nevera. Puedes omitir este paso y hacerlo más tarde desde su ficha.",
                                color = TextoPrincipal,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // ---------------- Paso 1 ----------------
                TarjetaCristal {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumeroPaso(1)
                        Spacer(Modifier.width(10.dp))
                        Text("Pide la información a ChatGPT", color = TextoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "MiNevera es 100 % local y no se conecta a internet. Copia el prompt, pídeselo a ChatGPT (u otra IA) y vuelve aquí con su respuesta.",
                        color = TextoSecundario,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    // Vista previa del prompt (seleccionable y desplazable)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF071823))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = prompt,
                                color = TextoSecundario,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    BotonPrincipal(
                        texto = "Copiar y abrir ChatGPT",
                        onClick = { copiarYAbrirChatGPT() },
                        icono = Icons.AutoMirrored.Rounded.OpenInNew
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotonSecundario(
                            texto = "Solo copiar",
                            onClick = {
                                if (copiar(prompt)) {
                                    Toast.makeText(context, "Prompt copiado al portapapeles", Toast.LENGTH_SHORT).show()
                                }
                            },
                            icono = Icons.Rounded.ContentCopy,
                            modifier = Modifier.weight(1f)
                        )
                        BotonSecundario(
                            texto = "Compartir",
                            onClick = { compartir(prompt) },
                            icono = Icons.Rounded.Share,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ---------------- Paso 2 ----------------
                TarjetaCristal {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumeroPaso(2)
                        Spacer(Modifier.width(10.dp))
                        Text("Pega aquí la respuesta de ChatGPT", color = TextoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Copia toda la respuesta y pégala aquí. La app buscará el bloque JSON aunque haya texto alrededor.",
                        color = TextoSecundario,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = respuesta,
                        onValueChange = {
                            respuesta = it
                            if (error != null) error = null
                        },
                        placeholder = { Text("Pega aquí la respuesta completa…") },
                        minLines = 6,
                        maxLines = 12,
                        colors = coloresCampo(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RojoAlerta.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, RojoAlerta.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = RojoAlerta, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(text = error.orEmpty(), color = Color(0xFFFFC9C9), fontSize = 13.sp, lineHeight = 18.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    BotonPrincipal(
                        texto = "Interpretar y guardar",
                        onClick = { interpretarRespuesta() },
                        icono = Icons.Rounded.Check,
                        habilitado = respuesta.isNotBlank()
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Truco: si ChatGPT no responde con el JSON, dile «Devuélveme solo el bloque JSON entre ${PromptChatGPT.MARCA_INICIO} y ${PromptChatGPT.MARCA_FIN}».",
                        color = TextoTenue,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                if (esNuevo) {
                    TextButton(
                        onClick = onCerrar,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Omitir por ahora",
                            color = TextoSecundario,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumeroPaso(numero: Int) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Hielo.copy(alpha = 0.18f))
            .border(1.dp, Hielo.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(numero.toString(), color = Hielo, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}
