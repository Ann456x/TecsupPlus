package com.tecsup.tecsupplus.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.tecsupplus.ui.viewmodel.CuotaPensionItem

@Composable
fun GuiaPensionesCard(
    codigoAlumno: String,
    cuotas: List<CuotaPensionItem>
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var mostrarPasosPago by remember { mutableStateOf(false) }

    val proximaCuota = cuotas.firstOrNull { !it.pagada }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Estado de Pensiones y Pagos", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF002B49))
                    Text("Código de pago: $codigoAlumno", fontSize = 11.sp, color = Color(0xFF0277BD), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(codigoAlumno))
                        Toast.makeText(context, "Código $codigoAlumno copiado", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Copiar Código", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (proximaCuota != null) {
                Surface(color = Color(0xFFFFF8E1), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Próximo vencimiento: ${proximaCuota.concepto}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFE65100))
                            Text("Vence: ${proximaCuota.vencimiento}", fontSize = 10.sp, color = Color.DarkGray)
                        }
                        Text("S/ ${String.format("%.2f", proximaCuota.montoSoles)}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFFE65100))
                    }
                }
            }

            cuotas.forEach { c ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(c.concepto, fontSize = 11.sp, color = Color.DarkGray, modifier = Modifier.weight(1f))
                    Text(
                        text = if (c.pagada) "PAGADO" else "PENDIENTE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (c.pagada) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }

            TextButton(
                onClick = { mostrarPasosPago = !mostrarPasosPago },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (mostrarPasosPago) "Ocultar guía de pago digital ▲" else "Ver cómo pagar por Yape / BCP / Interbank ▼",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0277BD)
                )
            }

            if (mostrarPasosPago) {
                Surface(color = Color(0xFFF1F8E9), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("1. Abre Yape (Yapear Servicios), Banca Móvil BCP o Interbank.", fontSize = 11.sp, color = Color(0xFF1B5E20))
                        Text("2. Busca la empresa 'TECSUP' → Pago de Pensiones.", fontSize = 11.sp, color = Color(0xFF1B5E20))
                        Text("3. Ingresa tu código de alumno ($codigoAlumno) y confirma el monto.", fontSize = 11.sp, color = Color(0xFF1B5E20))
                        Text("4. El comprobante se sincroniza automáticamente con Tesorería (Sector 1).", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}