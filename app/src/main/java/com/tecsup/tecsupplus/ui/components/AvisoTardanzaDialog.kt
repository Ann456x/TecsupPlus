package com.tecsup.tecsupplus.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.tecsupplus.data.local.UsuarioEntity
import com.tecsup.tecsupplus.ui.viewmodel.ClaseProximaHorario

@Composable
fun AvisoTardanzaDialog(
    user: UsuarioEntity,
    proximaClase: ClaseProximaHorario,
    minutosEstimadosGps: Int,
    gpsActivo: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val plantillaInicial = remember(user, proximaClase, minutosEstimadosGps, gpsActivo) {
        val detalleGps = if (gpsActivo) {
            "Según mi ubicación GPS llegaré en aproximadamente $minutosEstimadosGps minutos."
        } else {
            "Llegaré en aproximadamente 10 minutos."
        }
        "Estimado(a) ${proximaClase.docente}, soy ${user.nombreCompleto} (${user.carrera}). " +
            "Le aviso con anticipación que tendré una breve demora para la clase de ${proximaClase.curso} " +
            "en ${proximaClase.aula}.$detalleGps Muchas gracias por su comprensión."
    }

    var mensajePersonalizado by remember(plantillaInicial) { mutableStateOf(plantillaInicial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = Color.White,
        title = {
            Column {
                Text(
                    text = "Avisar Tardanza al Docente",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF002B49)
                )
                Text(
                    text = "${proximaClase.docente} •${proximaClase.curso}",
                    fontSize = 11.sp,
                    color = Color(0xFF0277BD)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Puedes editar el mensaje sugerido o escribir tu propio motivo:",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
                OutlinedTextField(
                    value = mensajePersonalizado,
                    onValueChange = { mensajePersonalizado = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                    label = { Text("Tu mensaje para el docente", fontSize = 11.sp) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = {
                            mensajePersonalizado = "Estimado(a) ${proximaClase.docente}, soy${user.nombreCompleto}. Hay tráfico en ruta hacia Tecsup, llego en $minutosEstimadosGps min a${proximaClase.aula}."
                        },
                        label = { Text("Tráfico en ruta", fontSize = 10.sp) }
                    )
                    AssistChip(
                        onClick = { mensajePersonalizado = "" },
                        label = { Text("Limpiar texto", fontSize = 10.sp) }
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val textoCodificado = Uri.encode(mensajePersonalizado)
                        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=$textoCodificado"))
                        try {
                            context.startActivity(waIntent)
                        } catch (_: Exception) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, mensajePersonalizado)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Enviar aviso de tardanza"))
                        }
                        onDismiss()
                    },
                    enabled = mensajePersonalizado.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                    onClick = {
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${proximaClase.correoDocente}")
                            putExtra(Intent.EXTRA_SUBJECT, "Aviso de tardanza - ${proximaClase.curso} (${user.nombreCompleto})")
                            putExtra(Intent.EXTRA_TEXT, mensajePersonalizado)
                        }
                        try {
                            context.startActivity(Intent.createChooser(emailIntent, "Enviar correo al docente"))
                        } catch (_: Exception) { }
                        onDismiss()
                    },
                    enabled = mensajePersonalizado.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD))
                ) {
                    Text("Correo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", fontSize = 12.sp, color = Color.Gray)
            }
        }
    )
}