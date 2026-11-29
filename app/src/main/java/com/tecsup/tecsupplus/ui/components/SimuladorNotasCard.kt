package com.tecsup.tecsupplus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.tecsupplus.ui.viewmodel.CursoResumenSimulacion
import java.util.Locale

@Composable
fun SimuladorNotasCard(
    cursos: List<CursoResumenSimulacion>,
    notasSimuladasMap: Map<String, Float>,
    promedioPonderado: Double,
    creditosAprobados: Int,
    totalCreditos: Int,
    onNotaSimuladaChange: (String, Float) -> Unit,
    onResetSimulacion: () -> Unit,
    onExportarCsvClick: () -> Unit,
    esBecadoInicial: Boolean = false
) {
    var modoBecado by remember(esBecadoInicial) { mutableStateOf(esBecadoInicial) }
    var etapaUltimosCiclos by remember { mutableStateOf(false) }

    val colorPonderado by animateColorAsState(
        targetValue = when {
            promedioPonderado >= 16.5 -> Color(0xFFFFD54F)
            promedioPonderado >= 14.5 -> Color(0xFF69F0AE)
            promedioPonderado >= 13.0 -> Color(0xFFFFB74D)
            else -> Color(0xFFFF8A80)
        },
        animationSpec = tween(300),
        label = "colorPonderado"
    )

    val cursosDesaprobados = cursos.count { c ->
        val n5 = (notasSimuladasMap[c.nombre] ?: c.nota5Actual.toFloat()).toDouble()
        c.promedioConNota5(n5) < 13.0
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIMULADOR DE MÉRITO, BECA Y EMPLEABILIDAD",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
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
                                text = String.format(Locale.US, "%.2f", promedioPonderado),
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

                    // Selectores interactivos de Perfil (Regular vs Becado) y Etapa (Ciclos 1-4 vs 5-6)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !modoBecado,
                            onClick = { modoBecado = false },
                            label = { Text("Regular", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFFD54F),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        FilterChip(
                            selected = modoBecado,
                            onClick = { modoBecado = true },
                            label = { Text("Becado (≥14.5)", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF69F0AE),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        FilterChip(
                            selected = etapaUltimosCiclos,
                            onClick = { etapaUltimosCiclos = !etapaUltimosCiclos },
                            label = {
                                Text(
                                    text = if (etapaUltimosCiclos) "5°–6° Ciclo" else "1°–4° Ciclo",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4FC3F7),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
            }
        }

        // PANEL DE INCENTIVOS ANTI-CONFORMISMO (Beca, Descuento Pensión y Filtro Empresas)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "METAS DE EXCELENCIA E INCENTIVOS TECSUP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF002B49)
                )

                // 1. Indicador de Retención de Beca o Nivel de Mérito
                if (modoBecado) {
                    val mantieneBeca = promedioPonderado >= 14.5 && cursosDesaprobados == 0
                    val faltaBeca = (14.5 - promedioPonderado).coerceAtLeast(0.0)
                    Surface(
                        color = if (mantieneBeca) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (mantieneBeca) "🎓 BECA ACTIVA Y PROTEGIDA (Meta ≥ 14.5)"
                                else "🚨 RIESGO DE PÉRDIDA DE BECA (Mín. 14.5 y 0 jalados)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (mantieneBeca) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                            )
                            Text(
                                text = when {
                                    mantieneBeca -> "Cumples el requisito de beca con +${String.format(Locale.US, "%.2f", promedioPonderado - 14.5)} pts de colchón."
                                    cursosDesaprobados > 0 -> "Aunque tu promedio sea ${String.format(Locale.US, "%.2f", promedioPonderado)}, tienes $cursosDesaprobados curso(s) < 13.0 y pierdes el beneficio."
                                    promedioPonderado >= 13.0 -> "Apruebas el ciclo, pero te faltan +${String.format(Locale.US, "%.2f", faltaBeca)} pts para conservar tu beca."
                                    else -> "Debajo de 13.0 pierdes el ciclo y la beca. Sube +${String.format(Locale.US, "%.2f", faltaBeca)} pts."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFF334155)
                            )
                        }
                    }
                } else {
                    val nivelMerito = when {
                        promedioPonderado >= 18.0 -> "🏆 Décimo Superior (Cuadro de Honor)"
                        promedioPonderado >= 16.5 -> "🥇 Quinto Superior (Matrícula Preferencial)"
                        promedioPonderado >= 15.0 -> "🥈 Tercio Superior (Constancia Oficial)"
                        promedioPonderado >= 13.0 -> "⚠️ Zona Aprobado al Límite (Sin beneficios de mérito)"
                        else -> "🚨 Zona Riesgo Académico (< 13.0)"
                    }
                    Surface(
                        color = if (promedioPonderado >= 15.0) Color(0xFFE3F2FD) else Color(0xFFFFF8E1),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(nivelMerito, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF002B49))
                            if (promedioPonderado in 13.0..14.99) {
                                Text(
                                    text = "Conformarte con 13.0 te deja fuera del Tercio Superior. Sube +${String.format(Locale.US, "%.2f", 15.0 - promedioPonderado)} pts para desbloquear beneficios.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF7C2D12)
                                )
                            }
                        }
                    }
                }

                // 2. Descuento en Pensión por Mérito Académico
                val (tituloDscto, detalleDscto, colorDscto) = when {
                    promedioPonderado >= 18.0 -> Triple(
                        "💰 Descuento 50% en Pensión Desbloqueado (Décimo Superior)",
                        "Ahorro estimado: ~S/ 600 mensuales en el siguiente ciclo académico.",
                        Color(0xFF1B5E20)
                    )
                    promedioPonderado >= 16.5 -> Triple(
                        "💰 Descuento 20% en Pensión Desbloqueado (Quinto Superior)",
                        "Ahorro estimado: ~S/ 240/mes. Te faltan +${String.format(Locale.US, "%.2f", 18.0 - promedioPonderado)} pts para el 50%.",
                        Color(0xFF0277BD)
                    )
                    else -> Triple(
                        "💳 Meta Descuento en Pensión (20% con ≥ 16.5)",
                        "Te faltan +${String.format(Locale.US, "%.2f", 16.5 - promedioPonderado)} pts en tu ponderado para recategorización por mérito.",
                        Color(0xFF475569)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tituloDscto, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = colorDscto)
                    Text(detalleDscto, fontSize = 11.sp, color = Color(0xFF475569))
                }

                Divider(color = Color(0xFFE2E8F0))

                // 3. Filtro Empresas Top Arequipa (adaptado a Ciclos 1°-4° vs Ciclos 5°-6°)
                val cumpleEmpresa = promedioPonderado >= 15.0 && cursosDesaprobados == 0
                val faltaEmpresa = (15.0 - promedioPonderado).coerceAtLeast(0.0)
                if (etapaUltimosCiclos) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (cumpleEmpresa) "🏢 Pasaporte Prácticas Top Desbloqueado (5°–6° Ciclo)"
                            else "🔒 Filtro Empresas Top Arequipa (Requiere ≥ 15.0)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (cumpleEmpresa) Color(0xFF1B5E20) else Color(0xFFB45309)
                        )
                        Text(
                            text = if (cumpleEmpresa) "Cumples el filtro académico de Cerro Verde, Ferreyros y empresas TI líderes."
                            else "Te faltan +${String.format(Locale.US, "%.2f", faltaEmpresa)} pts para pasar el corte de Tercio Superior en convocatorias.",
                            fontSize = 11.sp,
                            color = Color(0xFF475569)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (cumpleEmpresa) "📈 Ruta Acumulada Empleabilidad: En Rango Competitivo (≥ 15.0)"
                            else "⚠️ Alerta Promedio Acumulado (Ciclos 1°–4°)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (cumpleEmpresa) Color(0xFF0277BD) else Color(0xFFB45309)
                        )
                        Text(
                            text = if (cumpleEmpresa) "Tu promedio protege tu historial acumulado para postular a empresas top al llegar a 5° ciclo."
                            else "Sacar 13.0 hoy baja tu acumulado futuro. Sube +${String.format(Locale.US, "%.2f", faltaEmpresa)} pts para blindar tu perfil.",
                            fontSize = 11.sp,
                            color = Color(0xFF475569)
                        )
                    }
                }
            }
        }

        // Tarjetas interactivas por curso con doble meta (Aprobar 13.0 vs Mérito/Beca 15.0)
        cursos.forEach { curso ->
            val n5Sim = notasSimuladasMap[curso.nombre] ?: curso.nota5Actual.toFloat()
            val promProyectado = curso.promedioConNota5(n5Sim.toDouble())
            val aprobado = promProyectado >= 13.0
            val minAprobar = curso.notaMinimaRequeridaEnFinal(13.0)
            val metaObjetivo = if (modoBecado) 14.5 else 15.0
            val minObjetivo = curso.notaMinimaRequeridaEnFinal(metaObjetivo)

            val targetColor = when {
                promProyectado >= metaObjetivo -> Color(0xFF2E7D32)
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
                promProyectado >= metaObjetivo -> if (modoBecado) "BECA OK" else "MÉRITO"
                promProyectado >= 13.0 -> "AL LÍMITE"
                else -> "RIESGO"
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
                            val txtAprobar = if (minAprobar <= 20.0) "Aprobar (13): mín. ${String.format(Locale.US, "%.1f", minAprobar)}" else "Aprobar: requiere susti"
                            val txtMeta = if (minObjetivo <= 20.0) "Meta ${String.format(Locale.US, "%.1f", metaObjetivo)}: mín. ${String.format(Locale.US, "%.1f", minObjetivo)}" else "Meta ${String.format(Locale.US, "%.1f", metaObjetivo)}: al máximo"
                            Text(
                                text = "$txtAprobar  •  $txtMeta",
                                fontSize = 10.sp,
                                color = Color(0xFF475569)
                            )
                        }
                        Surface(
                            color = colorEstado.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.2f", promProyectado)} • $etiquetaEstado",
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
                            text = "Simular Eval. Final (10%): ${String.format(Locale.US, "%.1f", n5Sim)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF0277BD)
                        )
                        Text(
                            text = if (promProyectado >= metaObjetivo) "Cumple meta excelencia"
                            else if (aprobado) "Aprueba sin mérito"
                            else "Desaprueba",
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