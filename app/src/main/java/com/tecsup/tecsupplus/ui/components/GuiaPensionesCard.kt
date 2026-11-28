package com.tecsup.tecsupplus.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Estado de Pensiones y Pagos", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A))
                    Text("Código: $codigoAlumno", fontSize = 11.sp, color = Color(0xFF0277BD), fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(codigoAlumno))
                        Toast.makeText(context, "Código $codigoAlumno copiado", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Copiar Código", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (proximaCuota != null) {
                Surface(
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Próximo vencimiento: ${proximaCuota.concepto}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFB45309))
                            Text("Fecha límite: ${proximaCuota.vencimiento}", fontSize = 10.sp, color = Color(0xFF78350F))
                        }
                        Text(
                            text = "S/ ${String.format("%.2f", proximaCuota.montoSoles)}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFFB45309)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                cuotas.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.concepto, fontSize = 11.sp, color = Color(0xFF334155), modifier = Modifier.weight(1f))
                        Surface(
                            color = if (c.pagada) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (c.pagada) "PAGADO" else "PENDIENTE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (c.pagada) Color(0xFF166534) else Color(0xFF991B1B)
                            )
                        }
                    }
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
                Surface(
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("1. Abre Yape (Yapear Servicios), Banca Móvil BCP o Interbank.", fontSize = 11.sp, color = Color(0xFF14532D))
                        Text("2. Busca la empresa 'TECSUP' → Pago de Pensiones.", fontSize = 11.sp, color = Color(0xFF14532D))
                        Text("3. Ingresa tu código de alumno ($codigoAlumno) y confirma el monto.", fontSize = 11.sp, color = Color(0xFF14532D))
                        Text("4. El comprobante se sincroniza con Tesorería (Sector 1).", fontSize = 10.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }
    }
}