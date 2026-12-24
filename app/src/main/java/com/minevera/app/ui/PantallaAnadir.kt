package com.minevera.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.minevera.app.data.Alimento
import com.minevera.app.data.Imagenes
import com.minevera.app.data.Repositorio
import com.minevera.app.data.TipoAlimento
import com.minevera.app.data.formatearFechaLarga
import com.minevera.app.data.parsearFecha
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

private fun LocalDate.aMillisUtc(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.aFechaLocalUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/**
 * Formulario para añadir un alimento nuevo o editar uno existente.
 * Todos los campos salvo el nombre son opcionales: si no se rellenan, se guardan como "sin especificar".
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PantallaAnadir(
    alimentoExistente: Alimento?,
    repositorio: Repositorio,
    onVolver: () -> Unit,
    onGuardadoNuevo: (id: String, pedirInfo: Boolean) -> Unit,
    onGuardadoEdicion: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val esEdicion = alimentoExistente != null

    var nombre by rememberSaveable { mutableStateOf(alimentoExistente?.nombre.orEmpty()) }
    var tipo by rememberSaveable { mutableStateOf(alimentoExistente?.tipo) }
    var abierto by rememberSaveable { mutableStateOf(alimentoExistente?.abierto) }
    var cocinado by rememberSaveable { mutableStateOf(alimentoExistente?.cocinado) }
    var fechaCaducidad by rememberSaveable { mutableStateOf(alimentoExistente?.fechaCaducidad) }
    var descripcion by rememberSaveable { mutableStateOf(alimentoExistente?.descripcion.orEmpty()) }
    var nuevaFotoRuta by rememberSaveable { mutableStateOf<String?>(null) }
    var quitarFoto by rememberSaveable { mutableStateOf(false) }
    var errorNombre by remember { mutableStateOf(false) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    var procesandoFoto by remember { mutableStateOf(false) }

    // Foto que se muestra ahora mismo: la nueva (temporal), la guardada o ninguna.
    val fotoMostrada: File? = when {
        nuevaFotoRuta != null -> File(nuevaFotoRuta!!)
        quitarFoto -> null
        alimentoExistente?.foto != null -> repositorio.archivoFoto(alimentoExistente.foto)
        else -> null
    }

    fun usarNuevaFoto(destino: File) {
        val anterior = nuevaFotoRuta
        nuevaFotoRuta = destino.absolutePath
        quitarFoto = false
        if (anterior != null && anterior != destino.absolutePath) {
            runCatching { File(anterior).delete() }
        }
    }

    // --- Cámara del sistema (a través de FileProvider) ---
    var camaraArchivo by remember { mutableStateOf<File?>(null) }
    val launcherCamara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val archivo = camaraArchivo
        camaraArchivo = null
        if (exito && archivo != null && archivo.exists()) {
            scope.launch {
                procesandoFoto = true
                val destino = Imagenes.nuevoArchivoTemporal(context)
                val ok = Imagenes.procesar(context, Uri.fromFile(archivo), destino)
                if (ok) {
                    usarNuevaFoto(destino)
                } else {
                    destino.delete()
                    Toast.makeText(context, "No se ha podido procesar la foto", Toast.LENGTH_SHORT).show()
                }
                archivo.delete()
                procesandoFoto = false
            }
        } else {
            archivo?.delete()
        }
    }

    fun lanzarCamara() {
        try {
            val archivo = File(Imagenes.carpetaTemporal(context), "camara_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
            camaraArchivo = archivo
            launcherCamara.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, "No se ha encontrado una app de cámara", Toast.LENGTH_SHORT).show()
        }
    }

    // --- Galería (selector de fotos del sistema, sin permisos) ---
    val launcherGaleria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                procesandoFoto = true
                val destino = Imagenes.nuevoArchivoTemporal(context)
                val ok = Imagenes.procesar(context, uri, destino)
                if (ok) {
                    usarNuevaFoto(destino)
                } else {
                    destino.delete()
                    Toast.makeText(context, "No se ha podido leer la imagen", Toast.LENGTH_SHORT).show()
                }
                procesandoFoto = false
            }
        }
    }

    fun guardar(pedirInfo: Boolean) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            errorNombre = true
            return
        }

        val id = alimentoExistente?.id ?: UUID.randomUUID().toString()

        // Resolver la foto definitiva.
        var nombreFotoFinal = alimentoExistente?.foto
        val rutaNueva = nuevaFotoRuta
        if (rutaNueva != null) {
            val nombreNuevo = Imagenes.nuevoNombreFoto()
            val guardada = Imagenes.guardarDefinitiva(context, File(rutaNueva), nombreNuevo)
            if (guardada != null) {
                alimentoExistente?.foto?.let { repositorio.archivoFoto(it)?.delete() }
                nombreFotoFinal = guardada
                nuevaFotoRuta = null
            } else {
                Toast.makeText(context, "No se ha podido guardar la foto", Toast.LENGTH_SHORT).show()
            }
        } else if (quitarFoto) {
            alimentoExistente?.foto?.let { repositorio.archivoFoto(it)?.delete() }
            nombreFotoFinal = null
        }

        val alimento = Alimento(
            id = id,
            nombre = nombreLimpio,
            tipo = tipo,
            abierto = abierto,
            cocinado = cocinado,
            fechaCaducidad = fechaCaducidad,
            descripcion = descripcion.trim().ifEmpty { null },
            foto = nombreFotoFinal,
            fechaAnadido = alimentoExistente?.fechaAnadido ?: LocalDate.now().toString(),
            info = alimentoExistente?.info,
            // Si la fecha de caducidad no ha cambiado, se conserva el último aviso para no repetirlo.
            ultimoAviso = if (esEdicion && alimentoExistente?.fechaCaducidad == fechaCaducidad) {
                alimentoExistente.ultimoAviso
            } else {
                null
            }
        )
        repositorio.guardarAlimento(alimento)

        if (esEdicion) {
            onGuardadoEdicion()
        } else {
            onGuardadoNuevo(id, pedirInfo)
        }
    }

    FondoNevera {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior(
                titulo = if (esEdicion) "Editar alimento" else "Nuevo alimento",
                onVolver = onVolver
            )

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
                if (!esEdicion) {
                    Text(
                        text = "Rellena lo que sepas. Lo que dejes vacío se guardará como «sin especificar».",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // ---------------- Foto ----------------
                TarjetaCristal {
                    EtiquetaSeccion("Foto", "Opcional")
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A2030))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (fotoMostrada != null) {
                            AsyncImage(
                                model = fotoMostrada,
                                contentDescription = "Foto del alimento",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Surface(
                                onClick = {
                                    if (nuevaFotoRuta != null) {
                                        runCatching { File(nuevaFotoRuta!!).delete() }
                                        nuevaFotoRuta = null
                                    } else {
                                        quitarFoto = true
                                    }
                                },
                                shape = CircleShape,
                                color = Color(0xB305121C),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Quitar foto", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = Hielo.copy(alpha = 0.75f),
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Sin foto", color = TextoPrincipal, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(2.dp))
                                Text("Puedes hacerle una o elegir una de la galería", color = TextoTenue, fontSize = 12.5.sp)
                            }
                        }
                        if (procesandoFoto) {
                            Box(
                                modifier = Modifier.matchParentSize().background(Color(0x9905121C)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Hielo, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotonSecundario(
                            texto = "Hacer foto",
                            onClick = { lanzarCamara() },
                            icono = Icons.Rounded.PhotoCamera,
                            modifier = Modifier.weight(1f),
                            habilitado = !procesandoFoto
                        )
                        BotonSecundario(
                            texto = "Galería",
                            onClick = {
                                launcherGaleria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            icono = Icons.Rounded.PhotoLibrary,
                            modifier = Modifier.weight(1f),
                            habilitado = !procesandoFoto
                        )
                    }
                }

                // ---------------- Datos ----------------
                TarjetaCristal {
                    Text("Sobre el alimento", color = TextoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = {
                            nombre = it
                            if (it.isNotBlank()) errorNombre = false
                        },
                        label = { Text("Nombre *") },
                        placeholder = { Text("Ej.: Yogur natural") },
                        singleLine = true,
                        isError = errorNombre,
                        supportingText = if (errorNombre) {
                            { Text("Escribe un nombre para el alimento") }
                        } else {
                            null
                        },
                        colors = coloresCampo(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))
                    EtiquetaSeccion("Tipo de alimento", tipo?.etiqueta ?: "Sin especificar")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TipoAlimento.entries.forEach { t ->
                            ChipOpcion(
                                texto = t.etiqueta,
                                emoji = t.emoji,
                                seleccionado = tipo == t,
                                onClick = { tipo = if (tipo == t) null else t }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(16.dp))

                    EtiquetaSeccion(
                        "¿Está abierto o cerrado?",
                        when (abierto) {
                            true -> "Abierto"
                            false -> "Cerrado"
                            null -> "Sin especificar"
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChipOpcion("Abierto", seleccionado = abierto == true) {
                            abierto = if (abierto == true) null else true
                        }
                        ChipOpcion("Cerrado", seleccionado = abierto == false) {
                            abierto = if (abierto == false) null else false
                        }
                        ChipOpcion("Sin especificar", seleccionado = abierto == null) {
                            abierto = null
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    EtiquetaSeccion(
                        "¿Está cocinado?",
                        when (cocinado) {
                            true -> "Cocinado"
                            false -> "Crudo"
                            null -> "Sin especificar"
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChipOpcion("Cocinado", seleccionado = cocinado == true) {
                            cocinado = if (cocinado == true) null else true
                        }
                        ChipOpcion("Crudo (sin cocinar)", seleccionado = cocinado == false) {
                            cocinado = if (cocinado == false) null else false
                        }
                        ChipOpcion("Sin especificar", seleccionado = cocinado == null) {
                            cocinado = null
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(16.dp))

                    EtiquetaSeccion(
                        "Fecha de caducidad",
                        parsearFecha(fechaCaducidad)?.let { formatearFechaLarga(it) } ?: "Sin especificar"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BotonSecundario(
                            texto = if (fechaCaducidad == null) "Elegir fecha" else "Cambiar fecha",
                            onClick = { mostrarSelectorFecha = true },
                            icono = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (fechaCaducidad != null) {
                            IconoAccion(
                                icono = Icons.Rounded.Close,
                                descripcion = "Quitar fecha de caducidad",
                                onClick = { fechaCaducidad = null },
                                tint = TextoSecundario
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Si la dejas vacía, no pasa nada: se usará la duración que estime ChatGPT.",
                        color = TextoTenue,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { if (it.length <= 600) descripcion = it },
                        label = { Text("Descripción extra (opcional)") },
                        placeholder = { Text("Marca, si ya está un poco maduro, cuándo lo compraste…") },
                        minLines = 3,
                        maxLines = 5,
                        colors = coloresCampo(),
                        shape = RoundedCornerShape(14.dp),
                        supportingText = {
                            Text("Cualquier detalle que ayude a ChatGPT a responder mejor.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(2.dp))
                BotonPrincipal(
                    texto = when {
                        esEdicion -> "Guardar cambios"
                        else -> "Guardar y pedir información a ChatGPT"
                    },
                    onClick = { guardar(pedirInfo = true) },
                    icono = Icons.Rounded.Check
                )
                if (!esEdicion) {
                    TextButton(
                        onClick = { guardar(pedirInfo = false) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Guardar sin información de ChatGPT",
                            color = TextoSecundario,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Todo se guarda solo en tu teléfono. MiNevera no se conecta a internet.",
                    color = TextoTenue,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
        }
    }

    if (mostrarSelectorFecha) {
        val estadoFecha = rememberDatePickerState(
            initialSelectedDateMillis = (parsearFecha(fechaCaducidad) ?: LocalDate.now()).aMillisUtc()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarSelectorFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoFecha.selectedDateMillis?.let { fechaCaducidad = it.aFechaLocalUtc().toString() }
                    mostrarSelectorFecha = false
                }) {
                    Text("Aceptar", color = Hielo, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarSelectorFecha = false }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            }
        ) {
            DatePicker(state = estadoFecha, showModeToggle = false)
        }
    }
}
