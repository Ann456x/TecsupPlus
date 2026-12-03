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
    onSimular13Click: () -> Unit = {},
    onExportarCsvClick: () -> Unit,
    onExportarPdfClick: () -> Unit = {},
    esBecadoInicial: Boolean = false,
    modoVista: Int = 0 // 0: Completo, 1: Solo Consolidado Ejecutivo, 2: Solo Simulador Semanas 7-16
) {
    var modoBecado by remember(esBecadoInicial) { mutableStateOf(esBecadoInicial) }
    var verCicloPasado by remember(modoVista) { mutableStateOf(false) }

    val promedioMostrado = if (verCicloPasado) 15.40 else promedioPonderado

    val colorPonderado by animateColorAsState(
        targetValue = when {
            promedioMostrado >= 16.5 -> Color(0xFFFFD54F)
            promedioMostrado >= 14.5 -> Color(0xFF69F0AE)
            promedioMostrado >= 13.0 -> Color(0xFFFFB74D)
            else -> Color(0xFFFF8A80)
        },
        animationSpec = tween(300),
        label = "colorPonderado"
    )

    val cursosDesaprobados = if (verCicloPasado) 0 else cursos.count { c ->
        val n5 = (notasSimuladasMap[c.nombre] ?: c.nota5Actual.toFloat()).toDouble()
        c.promedioConNota5(n5) < 13.0
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Cabecera KPI simple y clara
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
                            text = if (verCicloPasado) "HISTORIAL CERRADO • CICLO 2026-1"
                            else if (modoVista == 1) "CONSOLIDADO OFICIAL • SEMANA 6 DE 16"
                            else if (modoVista == 2) "SIMULADOR PROYECCIÓN • SEMANAS 7 A 16"
                            else "BOLETA Y PROYECCIÓN • CICLO 2026-2",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = Color(0xFFFFD54F)
                        )
                        if (!verCicloPasado && modoVista != 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = onSimular13Click,
                                    color = Color(0xFFFFB74D).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Simular 13.0",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFD54F)
                                    )
                                }
                                Surface(
                                    onClick = onResetSimulacion,
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Restaurar",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (verCicloPasado) "Promedio Ciclo Pasado" else if (modoVista == 1) "Promedio Ponderado Actual" else "Promedio Proyectado",
                                fontSize = 11.sp,
                                color = Color(0xFFCFD8DC)
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", promedioMostrado),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = colorPonderado
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Créditos Aprobados", fontSize = 11.sp, color = Color(0xFFCFD8DC))
                            Text(
                                text = if (verCicloPasado) "$totalCreditos / $totalCreditos cr." else "$creditosAprobados / $totalCreditos cr.",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                        }
                    }

                    // Selectores simples: Ciclo Actual vs Ciclo Pasado + Perfil Regular/Becado
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !verCicloPasado,
                            onClick = { verCicloPasado = false },
                            label = { Text("Ciclo Actual", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFFD54F),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        FilterChip(
                            selected = verCicloPasado,
                            onClick = { verCicloPasado = true },
                            label = { Text("Ciclo Pasado", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4FC3F7),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        FilterChip(
                            selected = modoBecado,
                            onClick = { modoBecado = !modoBecado },
                            label = {
                                Text(
                                    text = if (modoBecado) "Becado (≥14.5)" else "Regular",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF69F0AE),
                                selectedLabelColor = Color(0xFF001E36),
                                labelColor = Color.White
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
            }
        }

        // Resumen compacto de metas (sin textos largos)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (modoBecado) {
                    val mantieneBeca = promedioMostrado >= 14.5 && cursosDesaprobados == 0
                    Surface(
                        color = if (mantieneBeca) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (mantieneBeca) "🎓 Beca Protegida (≥ 14.5 y 0 cursos jalados)"
                            else "🚨 Riesgo de perder beca (requiere ≥ 14.5 y aprobar todo)",
                            modifier = Modifier.padding(10.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (mantieneBeca) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                        )
                    }
                } else {
                    val estadoMerito = when {
                        promedioMostrado >= 18.0 -> "🏆 Décimo Superior • 50% Descuento en Pensión"
                        promedioMostrado >= 16.5 -> "🥇 Quinto Superior • 20% Descuento en Pensión"
                        promedioMostrado >= 15.0 -> "🥈 Tercio Superior • Apto Prácticas Empresas Top"
                        promedioMostrado >= 13.0 -> "⚠️ Aprobado al límite (Sube a ≥ 15.0 para Tercio Superior)"
                        else -> "🚨 En riesgo académico (< 13.0)"
                    }
                    Surface(
                        color = if (promedioMostrado >= 15.0) Color(0xFFE3F2FD) else Color(0xFFFFF8E1),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = estadoMerito,
                            modifier = Modifier.padding(10.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF002B49)
                        )
                    }
                }

                if (!verCicloPasado && promedioMostrado < 16.5) {
                    val faltaDscto = (16.5 - promedioMostrado).coerceAtLeast(0.0)
                    Text(
                        text = "💳 Te faltan +${String.format(Locale.US, "%.2f", faltaDscto)} pts para 20% de descuento en pensión (≥ 16.5).",
                        fontSize = 11.sp,
                        color = Color(0xFF475569)
                    )
                }
            }
        }

        // En modo 1 (Consolidado Ejecutivo) muestra tabla limpia sin sliders; en modo 2 (Simulador) muestra proyección Semanas 7-16
        if (modoVista == 1) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (verCicloPasado) "Resumen Cerrado • Ciclo 2026-1" else "Resumen General por Curso (Corte Semana 6 de 16)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF002B49)
                    )
                    cursos.forEach { curso ->
                        val notaPasada = ((curso.promedioConNota5(curso.nota5Actual) + 0.35).coerceIn(13.5, 18.8))
                        val promActual = if (verCicloPasado) notaPasada else curso.promedioConNota5(curso.nota5Actual)
                        val minAprobar = curso.notaMinimaRequeridaEnFinal(13.0)
                        val metaObj = if (modoBecado) 14.5 else 15.0
                        val colEst = when {
                            promActual >= metaObj -> Color(0xFF2E7D32)
                            promActual >= 13.0 -> Color(0xFF0277BD)
                            else -> Color(0xFFC62828)
                        }
                        val tagEst = when {
                            verCicloPasado -> "CERRADO"
                            promActual >= metaObj -> if (modoBecado) "BECA OK" else "MÉRITO"
                            promActual >= 13.0 -> "APROBADO"
                            else -> "RIESGO"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp)).padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(curso.nombre, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F172A))
                                Text(
                                    text = if (verCicloPasado) "Periodo 2026-1 • ${curso.creditos} créditos"
                                    else "Mín. en Eval. Final (N5) para 13.0: ${String.format(Locale.US, "%.1f", minAprobar.coerceAtLeast(0.0))} • ${curso.creditos} cr.",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Surface(color = colEst.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", promActual)} • $tagEst",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = colEst
                                )
                            }
                        }
                    }
                }
            }
        } else {
            cursos.forEach { curso ->
        cursos.forEach { curso ->
            val notaPasada = ((curso.promedioConNota5(curso.nota5Actual) + 0.35).coerceIn(13.5, 18.8))
            val n5Sim = notasSimuladasMap[curso.nombre] ?: curso.nota5Actual.toFloat()
            val promProyectado = if (verCicloPasado) notaPasada else curso.promedioConNota5(n5Sim.toDouble())
            val metaObjetivo = if (modoBecado) 14.5 else 15.0
            val minAprobar = curso.notaMinimaRequeridaEnFinal(13.0)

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
                verCicloPasado -> "CERRADO"
                promProyectado >= metaObjetivo -> if (modoBecado) "BECA OK" else "MÉRITO"
                promProyectado >= 13.0 -> "APROBADO"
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
                            Text(
                                text = if (verCicloPasado) "Periodo 2026-1 • Curso aprobado"
                                else if (minAprobar <= 20.0) "Nota mín. en Final para aprobar: ${String.format(Locale.US, "%.1f", minAprobar)}"
                                else "Requiere evaluación sustitutoria",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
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

                    if (!verCicloPasado) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Probar Eval. Final / Proyecto (N5): ${String.format(Locale.US, "%.1f", n5Sim)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFF0277BD)
                            )
                            Text(
                                text = if (promProyectado >= metaObjetivo) "Cumple meta"
                                else if (promProyectado >= 13.0) "Aprueba"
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
        }

        }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportarPdfClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF002B49)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text(
                    text = "Constancia PDF",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = onExportarCsvClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text(
                    text = "Excel (.CSV)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}