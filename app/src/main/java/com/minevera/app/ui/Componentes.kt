package com.minevera.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minevera.app.data.textoDiasCorto

/** Fondo degradado azul profundo, común a todas las pantallas. */
fun fondoNeveraBrush(): Brush = Brush.verticalGradient(
    colors = listOf(FondoNevera1, FondoNevera2, FondoNevera3, FondoNevera4)
)

@Composable
fun FondoNevera(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.fillMaxSize().background(fondoNeveraBrush()), content = content)
}

@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: () -> Unit,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onVolver,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.07f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver",
                    tint = TextoPrincipal,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = titulo,
            color = TextoPrincipal,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        acciones()
    }
}

@Composable
fun IconoAccion(
    icono: ImageVector,
    descripcion: String,
    onClick: () -> Unit,
    tint: Color = TextoPrincipal,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icono, contentDescription = descripcion, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}

/** Tarjeta con aspecto de cristal esmerilado. */
@Composable
fun TarjetaCristal(
    modifier: Modifier = Modifier,
    color: Color = SuperficieCristal.copy(alpha = 0.72f),
    borde: Color = BordeCristal,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .border(1.dp, borde, RoundedCornerShape(22.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun EtiquetaSeccion(texto: String, valor: String? = null, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = texto,
            color = TextoPrincipal,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (valor != null) {
            Text(text = valor, color = TextoSecundario, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Chip seleccionable con estilo propio (píldora oscura que se ilumina al seleccionarla). */
@Composable
fun ChipOpcion(
    texto: String,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(forma)
            .background(if (seleccionado) Hielo.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (seleccionado) Hielo else Color.White.copy(alpha = 0.14f), forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (emoji != null) {
            Text(text = emoji, fontSize = 14.sp)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = texto,
            color = if (seleccionado) Color(0xFFDFF6FF) else TextoSecundario,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.5.sp
        )
        if (seleccionado) {
            Spacer(Modifier.width(5.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Hielo,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Hielo,
            contentColor = Color(0xFF052031),
            disabledContainerColor = Color.White.copy(alpha = 0.10f),
            disabledContentColor = TextoSecundario
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = texto, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    colorBorde: Color = Color.White.copy(alpha = 0.18f),
    colorTexto: Color = TextoPrincipal,
    habilitado: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colorBorde),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = 0.04f),
            contentColor = colorTexto,
            disabledContentColor = TextoTenue
        ),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = texto, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun coloresCampo(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextoPrincipal,
    unfocusedTextColor = TextoPrincipal,
    disabledTextColor = TextoTenue,
    cursorColor = Hielo,
    focusedBorderColor = Hielo,
    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
    disabledBorderColor = Color.White.copy(alpha = 0.08f),
    errorBorderColor = RojoAlerta,
    focusedContainerColor = Color.White.copy(alpha = 0.04f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
    disabledContainerColor = Color.White.copy(alpha = 0.02f),
    errorContainerColor = Color.White.copy(alpha = 0.04f),
    focusedLabelColor = Hielo,
    unfocusedLabelColor = TextoSecundario,
    focusedPlaceholderColor = TextoTenue,
    unfocusedPlaceholderColor = TextoTenue,
    errorLabelColor = RojoAlerta,
    errorSupportingTextColor = RojoAlerta,
    focusedSupportingTextColor = TextoSecundario,
    unfocusedSupportingTextColor = TextoSecundario
)

fun colorParaDias(dias: Long?): Color = when {
    dias == null -> TextoSecundario
    dias <= 0L -> RojoAlerta
    dias == 1L -> Naranja
    dias <= 3L -> Ambar
    else -> VerdeOk
}

/** Pequeña insignia con los días que quedan: "3 d", "Mañana", "Hoy", "Caducado". */
@Composable
fun InsigniaDias(dias: Long?, modifier: Modifier = Modifier) {
    if (dias == null) return
    val color = colorParaDias(dias)
    val forma = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(forma)
            .background(Color(0xD905131D))
            .border(1.dp, color.copy(alpha = 0.55f), forma)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(
            text = textoDiasCorto(dias),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** Diálogo de confirmación con el estilo oscuro de la app. */
@Composable
fun DialogoConfirmar(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    destructivo: Boolean = true
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        containerColor = FondoDialogo,
        titleContentColor = TextoPrincipal,
        textContentColor = TextoSecundario,
        shape = RoundedCornerShape(24.dp),
        title = { Text(titulo, fontWeight = FontWeight.Bold, fontSize = 19.sp) },
        text = { Text(texto, fontSize = 14.5.sp, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text(
                    text = textoConfirmar,
                    color = if (destructivo) RojoAlerta else Hielo,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Cancelar", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/** Fila de "sin información" reutilizable en el detalle. */
@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(etiqueta, color = TextoSecundario, fontSize = 13.5.sp, modifier = Modifier.weight(0.42f))
        Text(
            text = valor,
            color = TextoPrincipal,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}
