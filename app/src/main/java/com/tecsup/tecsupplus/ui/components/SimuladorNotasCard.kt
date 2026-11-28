package com.tecsup.tecsupplus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    val colorPonderado by animateColorAsState(
        targetValue = if (promedioPonderado >= 13.0) Color(0xFF69F0AE) else Color(0xFFFF8A80),
        animationSpec = tween(300),
        label = "colorPonderado"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Cabecera KPI con degradado institucional
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF001E36), Color(0xFF026AA7))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIMULADOR PONDERADO DEL CICLO",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = Color(0xFFFFD54F)
                        )
                        Surface(
                            onClick = onResetSimulacion,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Restaurar",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("Promedio Proyectado", fontSize = 11.sp, color = Color(0xFFCFD8DC))
                            Text(
                                text = String.format("%.2f", promedioPonderado),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = colorPonderado
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Créditos Aprobados", fontSize = 11.sp, color = Color(0xFFCFD8DC))
                            Text(
                                text = "$creditosAprobados / $totalCreditos cr.",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Tarjetas interactivas por curso con borde fino y animaciones fluidas
        cursos.forEach { curso ->
            val n5Sim = notasSimuladasMap[curso.nombre] ?: curso.nota5Actual.toFloat()
            val promProyectado = curso.promedioConNota5(n5Sim.toDouble())
            val aprobado = promProyectado >= 13.0
            val minimaRequerida = curso.notaMinimaRequeridaEnFinal(13.0)

            val targetColor = when {
                promProyectado >= 14.5 -> Color(0xFF2E7D32)
                promProyectado >= 13.0 -> Color(0xFFEF6C00)
                else -> Color(0xFFC62828)
            }
            val colorEstado by animateColorAsState(targetValue = targetColor, animationSpec = tween(250), label = "estado")
            val progresoAnimado by animateFloatAsState(
                targetValue = (promProyectado / 20.0).toFloat().coerceIn(0f, 1f),
                animationSpec = tween(220),
                label = "progreso"
            )

            val etiquetaEstado = when {
                promProyectado >= 14.5 -> "SEGURO"
                promProyectado >= 13.0 -> "AL LÍMITE"
                else -> "EN RIESGO"
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(curso.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                            Text(
                                text = if (minimaRequerida <= 20.0) {
                                    "Meta 13.0: necesitas mín. ${String.format("%.1f", minimaRequerida)} en Final"
                                } else {
                                    "Requiere evaluación sustitutoria"
                                },
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Surface(
                            color = colorEstado.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${String.format("%.2f", promProyectado)} • $etiquetaEstado",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = colorEstado
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progresoAnimado },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colorEstado,
                        trackColor = Color(0xFFF1F5F9)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Simular Eval. Final (10%): ${String.format("%.1f", n5Sim)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF0277BD)
                        )
                        Text(
                            text = if (aprobado) "Aprueba el curso" else "Desaprueba",
                            fontSize = 11.sp,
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
                            activeTrackColor = colorEstado,
                            inactiveTrackColor = Color(0xFFE2E8F0)
                        )
                    )
                }
            }
        }

        Button(
            onClick = onExportarCsvClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text(
                text = "Exportar Consolidado a Excel (.CSV)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}