package com.minevera.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.minevera.app.data.Alimento
import com.minevera.app.data.Notificaciones
import com.minevera.app.data.Repositorio
import com.minevera.app.data.TipoAlimento
import com.minevera.app.data.caducidad
import com.minevera.app.data.ordenadosParaNevera

/**
 * Pantalla principal: el interior de la nevera.
 * Arriba el termómetro (4 °C), los alimentos en cuadraditos sobre bandejas de cristal
 * y el botón de añadir abajo a la derecha.
 */
@Composable
fun PantallaNevera(
    alimentos: List<Alimento>,
    repositorio: Repositorio,
    onAnadir: () -> Unit,
    onAbrirAlimento: (String) -> Unit,
    onAjustes: () -> Unit
) {
    val context = LocalContext.current
    var avisosDisponibles by remember { mutableStateOf(Notificaciones.puedeNotificar(context)) }

    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                avisosDisponibles = Notificaciones.puedeNotificar(context)
            }
        }
        ciclo.addObserver(observador)
        onDispose { ciclo.removeObserver(observador) }
    }

    val ordenados = remember(alimentos) { alimentos.ordenadosParaNevera() }
    val bandejas = remember(ordenados) { ordenados.chunked(3) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FondoNevera1, FondoNevera2, FondoNevera3, FondoNevera4),
                    startY = 0f,
                    endY = 1800f
                )
            )
    ) {
        // Paredes laterales: dan sensación de profundidad de nevera.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(14.dp)
                .background(Brush.horizontalGradient(listOf(Color(0x77000000), Color.Transparent)))
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(14.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x77000000))))
        )
        // Luz fría del techo.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth(0.8f)
                .height(64.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x557FD8FF), Color(0x227FD8FF), Color.Transparent)
                    )
                )
        )

        Column(Modifier.fillMaxSize()) {
            CabeceraNevera(alimentos = alimentos, onAjustes = onAjustes)
            if (!avisosDisponibles) {
                AvisoActivarAvisos(onClick = onAjustes)
            }
            if (ordenados.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
                ) {
                    item { NeveraVacia() }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(bandejas) { _, grupo ->
                        BandejaConAlimentos(grupo, repositorio, onAbrirAlimento)
                    }
                    item { CajonVerduras() }
                }
            }
        }

        // Botón de añadir alimento: abajo a la derecha.
        ExtendedFloatingActionButton(
            onClick = onAnadir,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = Hielo,
            contentColor = Color(0xFF052031),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp, pressedElevation = 14.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text("Añadir alimento", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun CabeceraNevera(alimentos: List<Alimento>, onAjustes: () -> Unit) {
    val porCaducar = alimentos.count { alimento ->
        val dias = alimento.caducidad()?.diasRestantes
        dias != null && dias in 0L..2L
    }
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "MI NEVERA",
                    color = Hielo.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Interior",
                    color = TextoPrincipal,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            DisplayTemperatura()
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onAjustes,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Ajustes",
                        tint = TextoSecundario,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ResumenChip("🧊", if (alimentos.size == 1) "1 alimento" else "${alimentos.size} alimentos", TextoSecundario)
            if (porCaducar > 0) {
                Spacer(Modifier.width(8.dp))
                ResumenChip("⚠️", if (porCaducar == 1) "1 por caducar" else "$porCaducar por caducar", Ambar)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Hielo.copy(alpha = 0.55f), Color.Transparent)))
        )
    }
}

@Composable
private fun DisplayTemperatura() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A2233),
        border = BorderStroke(1.dp, Hielo.copy(alpha = 0.45f)),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.AcUnit, contentDescription = "Temperatura de la nevera", tint = Hielo, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text("4°C", color = Color(0xFFDFF6FF), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ResumenChip(emoji: String, texto: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 12.sp)
        Spacer(Modifier.width(5.dp))
        Text(texto, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AvisoActivarAvisos(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Ambar.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Ambar.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Ambar, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Activa los avisos para que te avisemos antes de que caduque algo",
                color = Ambar,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text("Activar", color = Ambar, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun BandejaConAlimentos(
    grupo: List<Alimento>,
    repositorio: Repositorio,
    onAbrir: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            grupo.forEach { alimento ->
                TarjetaAlimento(
                    alimento = alimento,
                    repositorio = repositorio,
                    onClick = { onAbrir(alimento.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            repeat(3 - grupo.size) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(3.dp))
        Bandeja()
    }
}

@Composable
private fun TarjetaAlimento(
    alimento: Alimento,
    repositorio: Repositorio,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forma = RoundedCornerShape(18.dp)
    val tipo = alimento.tipo ?: TipoAlimento.OTROS
    val colorBase = Color(tipo.color)
    val fondo = Brush.verticalGradient(
        listOf(lerp(colorBase, Color.White, 0.10f), lerp(colorBase, Color(0xFF04101A), 0.64f))
    )
    val archivoFoto = remember(alimento.foto) { repositorio.archivoFoto(alimento.foto) }
    val dias = alimento.caducidad()?.diasRestantes

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(forma)
            .background(fondo)
            .border(1.dp, Color.White.copy(alpha = 0.14f), forma)
            .clickable(onClick = onClick)
    ) {
        if (archivoFoto != null) {
            AsyncImage(
                model = archivoFoto,
                contentDescription = alimento.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            // Emoji del tipo de alimento dentro de un círculo esmerilado.
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-7).dp)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(tipo.emoji, fontSize = 29.sp)
            }
        }

        // Degradado inferior para que el nombre siempre se lea bien.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC05121C), Color(0xEE05121C)))
                )
        )

        Text(
            text = alimento.nombre,
            color = Color.White,
            fontSize = 12.5.sp,
            lineHeight = 14.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, end = 6.dp, bottom = 7.dp)
        )

        InsigniaDias(
            dias = dias,
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
        )
    }
}

/** Bandeja de cristal con perfil metálico, como las de una nevera de verdad. */
@Composable
private fun Bandeja(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(20.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x667FD8FF),
                        0.30f to Color(0x28FFFFFF),
                        0.65f to Color(0x334FC3F7),
                        1f to Color(0xB30A1A26)
                    )
                )
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xCCDFF6FF), Color.Transparent)))
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1F4257), Color(0xFF9FD9F5), Color(0xFF2C5872), Color(0xFFB9E6FB), Color(0xFF1F4257))
                    )
                )
        )
    }
}

@Composable
private fun CajonVerduras() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0x3367B7E0), Color(0xAA0A1B28))))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
    ) {
        Text(
            text = "Cajón de verduras",
            color = TextoSecundario.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp)
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
                .width(46.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Color(0xFF3A6079), Color(0xFF9FD9F5), Color(0xFF3A6079))))
        )
    }
}

@Composable
private fun NeveraVacia() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Hielo.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("🧊", fontSize = 38.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Tu nevera está vacía",
            color = TextoPrincipal,
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Añade lo que guardes y te ayudaré a saber cuánto dura, cómo conservarlo y con qué aprovecharlo.",
            color = TextoSecundario,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        Spacer(Modifier.height(34.dp))
        Bandeja()
        Spacer(Modifier.height(76.dp))
        Bandeja()
        Spacer(Modifier.height(76.dp))
        Bandeja()
        Spacer(Modifier.height(12.dp))
    }
}
