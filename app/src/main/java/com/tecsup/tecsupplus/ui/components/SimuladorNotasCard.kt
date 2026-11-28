package com.tecsup.tecsupplus.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.tecsupplus.ui.viewmodel.CursoResumenSimulacion

@Composable
fun SimuladorNotasCard(
    cursos: List<CursoResumenSimulacion>,
    notasSimuladasMap: Map<String, Float>,
    promedioPonderado: Double,
    creditosAprobados: Int,
    totalCreditos: Int,
    onNotaSimuladaChange: (String, Float) -> Unit,
    onResetSimulacion: () -> Unit,
    onExportarCsvClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Cabecera KPI visual del ciclo
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF002B49)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONSOLIDADO Y SIMULADOR DEL CICLO",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFFFD54F)
                    )
                    TextButton(
                        onClick = onResetSimulacion,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Restaurar notas", fontSize = 10.sp, color = Color(0xFF81D4FA))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("Promedio Ponderado Proyectado", fontSize = 10.sp, color = Color.LightGray)
                        Text(
                            text = String.format("%.2f", promedioPonderado),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (promedioPonderado >= 13.0) Color(0xFF81C784) else Color(0xFFFF8A80)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Créditos Aprobados", fontSize = 10.sp, color = Color.LightGray)
                        Text(
                            text = "$creditosAprobados / $totalCreditos cr.",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Tarjeta interactiva por cada curso con semáforo, barra de progreso y Slider
        cursos.forEach { curso ->
            val n5Sim = notasSimuladasMap[curso.nombre] ?: curso.nota5Actual.toFloat()
            val promProyectado = curso.promedioConNota5(n5Sim.toDouble())
            val aprobado = promProyectado >= 13.0
            val minimaRequerida = curso.notaMinimaRequeridaEnFinal(13.0)

            val colorEstado = when {
                promProyectado >= 14.5 -> Color(0xFF2E7D32)
                promProyectado >= 13.0 -> Color(0xFFEF6C00)
                else -> Color(0xFFC62828)
            }
            val etiquetaEstado = when {
                promProyectado >= 14.5 -> "SEGURO"
                promProyectado >= 13.0 -> "AL LÍMITE"
                else -> "EN RIESGO"
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(curso.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF002B49))
                            Text(
                                text = if (minimaRequerida <= 20.0) {
                                    "Necesitas mín. ${String.format("%.1f", minimaRequerida)} en Eval. Final para 13.0"
                                } else {
                                    "Requiere recuperación / sustitutorio"
                                },
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                        }
                        Surface(
                            color = colorEstado.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${String.format("%.2f", promProyectado)} • $etiquetaEstado",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = colorEstado
                            )
                        }
                    }

                    // Barra visual de progreso sobre 20
                    LinearProgressIndicator(
                        progress = { (promProyectado / 20.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        color = colorEstado,
                        trackColor = Color(0xFFECEFF1)
                    )

                    // Slider interactivo para simular la nota final (10%)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Simular Eval. Final (10%): ${String.format("%.1f", n5Sim)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0277BD)
                        )
                        Text(
                            text = if (aprobado) "Aprueba" else "Desaprueba",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorEstado
                        )
                    }

                    Slider(
                        value = n5Sim,
                        onValueChange = { onNotaSimuladaChange(curso.nombre, it) },
                        valueRange = 0f..20f,
                        steps = 39,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF0277BD),
                            activeTrackColor = colorEstado
                        )
                    )
                }
            }
        }

        // Botón de exportación real a Excel / CSV
        Button(
            onClick = onExportarCsvClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "📊 Exportar Consolidado a Excel (.CSV)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}