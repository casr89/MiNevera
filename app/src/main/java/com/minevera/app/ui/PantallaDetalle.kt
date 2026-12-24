package com.minevera.app.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.minevera.app.data.Alimento
import com.minevera.app.data.InfoChatGPT
import com.minevera.app.data.OrigenFecha
import com.minevera.app.data.Repositorio
import com.minevera.app.data.TipoAlimento
import com.minevera.app.data.caducidad
import com.minevera.app.data.formatearFechaCorta
import com.minevera.app.data.formatearFechaIsoLarga
import com.minevera.app.data.formatearFechaLarga
import com.minevera.app.data.parsearFecha
import com.minevera.app.data.textoDiasRestantes
import java.time.LocalDate

@Composable
fun PantallaDetalle(
    alimento: Alimento,
    repositorio: Repositorio,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onPedirInfo: () -> Unit,
    onEliminado: () -> Unit
) {
    var dialogo by remember { mutableStateOf<String?>(null) }
    val caducidad = alimento.caducidad()

    FondoNevera {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior(
                titulo = "Detalle",
                onVolver = onVolver,
                acciones = {
                    IconoAccion(
                        icono = Icons.Rounded.Edit,
                        descripcion = "Editar alimento",
                        onClick = onEditar
                    )
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ---------------- Cabecera con foto / emoji ----------------
                HeroeAlimento(alimento, repositorio)

                // ---------------- Estado de caducidad ----------------
                TarjetaCaducidad(alimento)

                // ---------------- Información de ChatGPT ----------------
                val info = alimento.info
                if (info == null) {
                    TarjetaCristal(borde = Hielo.copy(alpha = 0.32f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Hielo.copy(alpha = 0.14f))
                                    .border(1.dp, Hielo.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨", fontSize = 19.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Aún no hay información de ChatGPT",
                                    color = TextoPrincipal,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Pídele que te diga cuánto dura en la nevera, qué consideraciones tener y con qué aprovecharlo.",
                                    color = TextoSecundario,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        BotonPrincipal(
                            texto = "Obtener información con ChatGPT",
                            onClick = onPedirInfo,
                            icono = Icons.AutoMirrored.Rounded.OpenInNew
                        )
                    }
                } else {
                    TarjetasInfo(info, alimento, onPedirInfo)
                }

                // ---------------- Datos del alimento ----------------
                TarjetaCristal {
                    Text("Detalles del alimento", color = TextoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(4.dp))
                    FilaDato("Tipo", alimento.tipo?.etiqueta ?: "Sin especificar")
                    FilaDato(
                        "Estado",
                        when (alimento.abierto) {
                            true -> "Abierto"
                            false -> "Cerrado"
                            null -> "Sin especificar"
                        }
                    )
                    FilaDato(
                        "Cocinado",
                        when (alimento.cocinado) {
                            true -> "Cocinado"
                            false -> "Crudo (sin cocinar)"
                            null -> "Sin especificar"
                        }
                    )
                    FilaDato(
                        "Caducidad",
                        parsearFecha(alimento.fechaCaducidad)?.let { formatearFechaLarga(it) } ?: "Sin especificar"
                    )
                    FilaDato("Añadido", formatearFechaIsoLarga(alimento.fechaAnadido))
                    if (!alimento.descripcion.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(10.dp))
                        Text("Descripción extra", color = TextoSecundario, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(alimento.descripcion, color = TextoPrincipal, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }

                // ---------------- Acciones ----------------
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotonSecundario(
                        texto = "Editar",
                        onClick = onEditar,
                        icono = Icons.Rounded.Edit,
                        modifier = Modifier.weight(1f)
                    )
                    BotonSecundario(
                        texto = "Eliminar",
                        onClick = { dialogo = "eliminar" },
                        icono = Icons.Rounded.Delete,
                        colorBorde = RojoAlerta.copy(alpha = 0.40f),
                        colorTexto = RojoAlerta,
                        modifier = Modifier.weight(1f)
                    )
                }
                BotonPrincipal(
                    texto = "Me lo he comido",
                    onClick = { dialogo = "comido" },
                    icono = Icons.Rounded.Restaurant
                )

                if (caducidad == null) {
                    Text(
                        text = "Consejo: indica la fecha de caducidad o pide información a ChatGPT para que pueda avisarte antes de que se ponga malo.",
                        color = TextoTenue,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }

    when (dialogo) {
        "comido" -> DialogoConfirmar(
            titulo = "¿Te lo has comido?",
            texto = "«${alimento.nombre}» se quitará de tu nevera.",
            textoConfirmar = "Sí, quitarlo",
            onConfirmar = {
                dialogo = null
                repositorio.eliminarAlimento(alimento.id)
                onEliminado()
            },
            onCancelar = { dialogo = null },
            destructivo = false
        )
        "eliminar" -> DialogoConfirmar(
            titulo = "Eliminar alimento",
            texto = "Se borrarán la foto y toda la información de «${alimento.nombre}».",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                dialogo = null
                repositorio.eliminarAlimento(alimento.id)
                onEliminado()
            },
            onCancelar = { dialogo = null }
        )
    }
}

@Composable
private fun HeroeAlimento(alimento: Alimento, repositorio: Repositorio) {
    val tipo = alimento.tipo ?: TipoAlimento.OTROS
    val colorBase = Color(tipo.color)
    val archivoFoto = remember(alimento.foto) { repositorio.archivoFoto(alimento.foto) }
    val forma = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clip(forma)
            .background(
                Brush.linearGradient(
                    listOf(lerp(colorBase, Color.White, 0.08f), lerp(colorBase, Color(0xFF04101A), 0.70f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), forma)
    ) {
        if (archivoFoto != null) {
            AsyncImage(
                model = archivoFoto,
                contentDescription = alimento.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 36.dp)
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(tipo.emoji, fontSize = 52.sp)
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(130.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC205121C), Color(0xF205121C))))
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = alimento.nombre,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                alimento.tipo?.let { MiniEtiqueta(it.etiqueta, conEmoji = it.emoji) }
                when (alimento.abierto) {
                    true -> MiniEtiqueta("Abierto")
                    false -> MiniEtiqueta("Cerrado")
                    null -> Unit
                }
                when (alimento.cocinado) {
                    true -> MiniEtiqueta("Cocinado")
                    false -> MiniEtiqueta("Crudo")
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun MiniEtiqueta(texto: String, conEmoji: String? = null) {
    val forma = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(forma)
            .background(Color(0x9905121C))
            .border(1.dp, Color.White.copy(alpha = 0.22f), forma)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (conEmoji != null) {
            Text(conEmoji, fontSize = 11.sp)
            Spacer(Modifier.width(4.dp))
        }
        Text(texto, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun TarjetaCaducidad(alimento: Alimento) {
    val caducidad = alimento.caducidad()
    val dias = caducidad?.diasRestantes
    val color = colorParaDias(dias)

    TarjetaCristal(
        color = if (caducidad != null) color.copy(alpha = 0.10f) else SuperficieCristal.copy(alpha = 0.72f),
        borde = if (caducidad != null) color.copy(alpha = 0.36f) else BordeCristal
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f))
                    .border(1.dp, color.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("⏳", fontSize = 19.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (caducidad != null) textoDiasRestantes(caducidad.diasRestantes) else "Sin fecha de caducidad",
                    color = if (caducidad != null) color else TextoPrincipal,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        caducidad == null -> "Indica una fecha o pide información a ChatGPT para calcularla."
                        caducidad.origen == OrigenFecha.MANUAL -> "Caducidad: ${formatearFechaLarga(caducidad.fecha)}"
                        else -> "Consumo estimado: ${formatearFechaLarga(caducidad.fecha)} (según ChatGPT)"
                    },
                    color = TextoSecundario,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun TarjetasInfo(info: InfoChatGPT, alimento: Alimento, onPedirInfo: () -> Unit) {
    // Duración en la nevera
    if (info.duracion.isNotBlank() || info.diasEstimados != null) {
        TarjetaCristal {
            CabeceraInfo("⏱️", "Duración en la nevera")
            Spacer(Modifier.height(10.dp))
            if (info.duracion.isNotBlank()) {
                Text(info.duracion, color = TextoPrincipal, fontSize = 14.5.sp, lineHeight = 21.sp)
            }
            val dias = info.diasEstimados
            if (dias != null) {
                if (info.duracion.isNotBlank()) Spacer(Modifier.height(10.dp))
                val base = parsearFecha(alimento.fechaAnadido) ?: LocalDate.now()
                val fechaEstimada = base.plusDays(dias.toLong())
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Hielo.copy(alpha = 0.12f))
                        .border(1.dp, Hielo.copy(alpha = 0.30f), RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "≈ ${if (dias == 1) "1 día" else "$dias días"}",
                        color = Hielo,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "  ·  hasta el ${formatearFechaCorta(fechaEstimada)}",
                        color = HieloSuave,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }

    // Alertas
    if (info.alertas.isNotEmpty()) {
        TarjetaCristal(
            color = Ambar.copy(alpha = 0.08f),
            borde = Ambar.copy(alpha = 0.34f)
        ) {
            CabeceraInfo("⚠️", "Avisos importantes", color = Ambar)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                info.alertas.forEach { alerta ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Ambar)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(alerta, color = TextoPrincipal, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Consideraciones
    if (info.consideraciones.isNotBlank()) {
        TarjetaCristal {
            CabeceraInfo("🧊", "Consideraciones")
            Spacer(Modifier.height(10.dp))
            Text(info.consideraciones, color = TextoPrincipal, fontSize = 14.5.sp, lineHeight = 21.sp)
        }
    }

    // Aprovechamiento
    if (info.aprovechamiento.isNotEmpty()) {
        TarjetaCristal {
            CabeceraInfo("🍽️", "Con qué aprovecharlo")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                info.aprovechamiento.forEach { idea ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Hielo)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(idea, color = TextoPrincipal, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Pie: fecha de la consulta y opción de actualizar
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val fecha = parsearFecha(info.fechaConsulta)?.let { formatearFechaLarga(it) }
        Text(
            text = if (fecha != null) "Respuesta interpretada el $fecha" else "Respuesta interpretada de ChatGPT",
            color = TextoTenue,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onPedirInfo) {
            Text("Actualizar", color = Hielo, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CabeceraInfo(emoji: String, titulo: String, color: Color = Hielo) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f))
                .border(1.dp, color.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text(titulo, color = TextoPrincipal, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
    }
}
