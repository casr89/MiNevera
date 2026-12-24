package com.minevera.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.minevera.app.data.Ajustes
import com.minevera.app.data.Notificaciones
import com.minevera.app.data.PlanificadorAvisos
import com.minevera.app.data.Repositorio

private fun abrirAjustesNotificacionesSistema(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Abre los ajustes del sistema para permitir las notificaciones", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
fun PantallaAjustes(
    ajustes: Ajustes,
    repositorio: Repositorio,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    var permisoOk by remember { mutableStateOf(Notificaciones.permisoConcedido(context)) }
    var sistemaOk by remember { mutableStateOf(Notificaciones.notificacionesHabilitadasEnSistema(context)) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                permisoOk = Notificaciones.permisoConcedido(context)
                sistemaOk = Notificaciones.notificacionesHabilitadasEnSistema(context)
            }
        }
        ciclo.addObserver(observador)
        onDispose { ciclo.removeObserver(observador) }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permisoOk = concedido
        sistemaOk = Notificaciones.notificacionesHabilitadasEnSistema(context)
        if (concedido) {
            Toast.makeText(context, "Notificaciones activadas", Toast.LENGTH_SHORT).show()
            PlanificadorAvisos.revisarAhora(context)
        } else {
            Toast.makeText(context, "Sin permiso no se pueden mostrar avisos", Toast.LENGTH_LONG).show()
        }
    }

    val puedeMostrar = permisoOk && sistemaOk

    FondoNevera {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior(titulo = "Ajustes", onVolver = onVolver)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ---------------- Avisos de caducidad ----------------
                TarjetaCristal {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Hielo.copy(alpha = 0.14f))
                                .border(1.dp, Hielo.copy(alpha = 0.32f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Hielo, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Avisarme antes de que caduque", color = TextoPrincipal, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Se comprueba en tu propio móvil, sin internet ni servidores.",
                                color = TextoSecundario,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = ajustes.avisosActivados,
                            onCheckedChange = { repositorio.actualizarAjustes(ajustes.copy(avisosActivados = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF052031),
                                checkedTrackColor = Hielo,
                                checkedBorderColor = Hielo,
                                uncheckedThumbColor = TextoSecundario,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.22f)
                            )
                        )
                    }

                    if (ajustes.avisosActivados) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(14.dp))
                        Text("Avisar con antelación de:", color = TextoPrincipal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(9.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChipOpcion(
                                texto = "1 día antes",
                                seleccionado = ajustes.diasAviso == 1,
                                onClick = { repositorio.actualizarAjustes(ajustes.copy(diasAviso = 1)) }
                            )
                            ChipOpcion(
                                texto = "2 días antes",
                                seleccionado = ajustes.diasAviso == 2,
                                onClick = { repositorio.actualizarAjustes(ajustes.copy(diasAviso = 2)) }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (ajustes.diasAviso == 1) {
                                "Te avisaremos el día antes de que caduque y también el mismo día si sigue en la nevera."
                            } else {
                                "Te avisaremos cuando falten 2 días o menos (también el día antes y el mismo día si sigue en la nevera)."
                            },
                            color = TextoTenue,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(14.dp))

                    if (puedeMostrar) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(VerdeOk))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Notificaciones permitidas",
                                color = VerdeOk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                Notificaciones.mostrarPrueba(context)
                                Toast.makeText(context, "Notificación de prueba enviada", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Probar", color = Hielo, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            text = if (!permisoOk) {
                                "Falta tu permiso para mostrar notificaciones."
                            } else {
                                "Las notificaciones de MiNevera están desactivadas en los ajustes del sistema."
                            },
                            color = Ambar,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        BotonSecundario(
                            texto = if (!permisoOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "Permitir notificaciones"
                            } else {
                                "Abrir ajustes del sistema"
                            },
                            onClick = {
                                if (!permisoOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    abrirAjustesNotificacionesSistema(context)
                                }
                            },
                            icono = Icons.Rounded.Notifications,
                            colorBorde = Ambar.copy(alpha = 0.5f),
                            colorTexto = Ambar,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // ---------------- Datos ----------------
                TarjetaCristal {
                    Text("Datos", color = TextoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tus alimentos, fotos y respuestas de ChatGPT se guardan solo en este teléfono. Si desinstalas la app o borras sus datos, se pierden.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    BotonSecundario(
                        texto = "Borrar todos los alimentos",
                        onClick = { confirmarBorrado = true },
                        icono = Icons.Rounded.DeleteForever,
                        colorBorde = RojoAlerta.copy(alpha = 0.40f),
                        colorTexto = RojoAlerta,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ---------------- Acerca de ----------------
                TarjetaCristal {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF10344A))
                                .border(1.dp, Hielo.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🧊", fontSize = 23.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("MiNevera", color = TextoPrincipal, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Versión 1.0.0 · Código abierto (GPL-3.0)", color = TextoSecundario, fontSize = 12.5.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Software libre y 100 % local. No tiene permiso de internet, no incluye publicidad ni analítica y no recopila ningún dato.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Los avisos de caducidad se calculan en el dispositivo: a partir de la fecha de caducidad que indiques o, si no la hay, de los días que estime ChatGPT para ese alimento en la nevera.",
                        color = TextoTenue,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    if (confirmarBorrado) {
        DialogoConfirmar(
            titulo = "Borrar todos los alimentos",
            texto = "Se eliminarán todos los alimentos, sus fotos y la información de ChatGPT. Los ajustes se conservan. Esta acción no se puede deshacer.",
            textoConfirmar = "Borrar todo",
            onConfirmar = {
                confirmarBorrado = false
                repositorio.borrarTodo()
                Toast.makeText(context, "Nevera vaciada", Toast.LENGTH_SHORT).show()
            },
            onCancelar = { confirmarBorrado = false }
        )
    }
}
