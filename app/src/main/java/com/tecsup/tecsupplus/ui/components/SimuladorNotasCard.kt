package com.tecsup.tecsupplus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    modoVista: Int = 0,
    semanaActual: Int = 6
) {
    var modoBecado by remember(esBecadoInicial) { mutableStateOf(esBecadoInicial) }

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
        val n5 = if (modoVista == 1) c.nota5Actual else (notasSimuladasMap[c.nombre] ?: c.nota5Actual.toFloat()).toDouble()
        c.promedioConNota5(n5) < 13.0
    }

        fun avanceRealCurso(c: CursoResumenSimulacion): Double {
        val notasConPeso = listOfNotNull(
            c.nota1.takeIf { it > 0.0 }?.let { it to 0.30 },
            c.nota2.takeIf { it > 0.0 }?.let { it to 0.20 },
            c.nota3.takeIf { it > 0.0 }?.let { it to 0.20 },
            c.nota4.takeIf { it > 0.0 }?.let { it to 0.20 },
            c.nota5Actual.takeIf { it > 0.0 }?.let { it to 0.10 }
        )
        val pesoTotal = notasConPeso.sumOf { it.second }
        if (pesoTotal <= 0.0) return 0.0
        return notasConPeso.sumOf { it.first * it.second } / pesoTotal
    }

    val promRealConsolidado = remember(cursos) {
        if (cursos.isEmpty()) 0.0
        else cursos.sumOf { avanceRealCurso(it) * it.creditos } / cursos.sumOf { it.creditos }.coerceAtLeast(1)
    }
        val notasRegistradasCount = remember(cursos) {
        cursos.maxOfOrNull { c ->
            listOf(c.nota1, c.nota2, c.nota3, c.nota4, c.nota5Actual).count { it > 0.0 }
        } ?: 0
    }
    val semanaAvance = maxOf(semanaActual, notasRegistradasCount).coerceIn(1, 16)
    val promCabecera = if (modoVista == 1) promRealConsolidado else promedioPonderado

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                            colors = listOf(Color(0xFF001E36), Color(0xFF003B73))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (modoVista == 1) "AVANCE DE CICLO • SEM $semanaAvance DE 16"
                            else "SIMULADOR PROYECCIÓN • 16 SEMANAS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = Color(0xFFFFD54F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = onSimular13Click,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Simular 13.0",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = onResetSimulacion,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Restaurar",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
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
                                text = if (modoVista == 1) "Promedio Ponderado Oficial" else "Promedio Proyectado (Sem 16)",
                                fontSize = 11.sp,
                                color = Color(0xFFCFD8DC)
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", promCabecera),
                                fontSize = 28.sp,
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
                    }
                }
            }
        }

        val (tituloMerito, colorMerito, bgMerito) = when {
            modoBecado && (promCabecera < 14.5 || cursosDesaprobados > 0) ->
                Triple("⚠️ Riesgo de Beca: requiere ≥ 14.5 y 0 cursos desaprobados", Color(0xFFC62828), Color(0xFFFFEBEE))
            modoBecado ->
                Triple("✅ Beca Activa Segura (Promedio ≥ 14.5)", Color(0xFF1B5E20), Color(0xFFE8F5E9))
            promCabecera >= 16.5 && cursosDesaprobados == 0 ->
                Triple("🏆 Quinto Superior • 20% Descuento Pensión", Color(0xFF7A5600), Color(0xFFFFF8E1))
            promCabecera >= 15.0 && cursosDesaprobados == 0 ->
                Triple("🥈 Tercio Superior • Apto Prácticas Empresas Top", Color(0xFF01579B), Color(0xFFE1F5FE))
            cursosDesaprobados > 0 ->
                Triple("⚠️ $cursosDesaprobados curso(s) en riesgo (< 13.0)", Color(0xFFC62828), Color(0xFFFFEBEE))
            else ->
                Triple("📚 Ciclo Regular • Meta Tercio Superior: 15.0", Color(0xFF334155), Color(0xFFF1F5F9))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bgMerito, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tituloMerito,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorMerito
                    )
                }
                if (promCabecera < 16.5) {
                    val faltaDscto = (16.5 - promCabecera).coerceAtLeast(0.0)
                    Text(
                        text = "💳 Te faltan +${String.format(Locale.US, "%.2f", faltaDscto)} pts para 20% de descuento en pensión (≥ 16.5).",
                        fontSize = 11.sp,
                        color = Color(0xFF475569)
                    )
                }
            }
        }

        if (modoVista == 1) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Boleta Académica Oficial • Avance Semana $semanaAvance de 16 (Room DB)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF002B49)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF002B49), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CURSO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        Text("EV1   EV2   PROM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
                    }
                    cursos.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = c.nombre,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", c.nota1)}  ${String.format(Locale.US, "%.1f", c.nota2)}  ${String.format(Locale.US, "%.2f", avanceRealCurso(c))}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF002B49)
                            )
                        }
                    }
                }
            }
        } else {
            cursos.forEach { curso ->
                val notasSemanas = remember(curso.nombre) {
                    mutableStateMapOf<Int, Float>().apply {
                        (6..16).forEach { w -> put(w, 0f) }
                    }
                }
                val semanasEditadas = remember(curso.nombre) {
                    mutableStateMapOf<Int, Boolean>()
                }

                fun notaSemanaValor(sem: Int): Double = when (sem) {
                    in 1..3 -> curso.nota1
                    in 4..5 -> curso.nota2
                    else -> (notasSemanas[sem] ?: 0f).toDouble()
                }

                fun pesoSemana(sem: Int): Double = if (sem == 16) 0.25 else 0.05

                fun calcularPromedioSemanas(): Double {
                    val activas = (1..16).filter { sem -> sem <= 5 || (semanasEditadas[sem] == true) }
                    val sumaPesos = activas.sumOf { sem -> pesoSemana(sem) }
                    if (sumaPesos <= 0.0) return 0.0
                    return activas.sumOf { sem -> notaSemanaValor(sem) * pesoSemana(sem) } / sumaPesos
                }

                                val semanasActivasCount = (1..16).count { sem -> sem <= 5 || (semanasEditadas[sem] == true) }
                val promProyectado = calcularPromedioSemanas()
                val metaObjetivo = if (modoBecado) 14.5 else 15.0
                val minAprobar = curso.notaMinimaRequeridaEnFinal(13.0)

                val pesoRestante = ((1..16).filter { sem -> sem > 5 && (semanasEditadas[sem] != true) }).sumOf { sem -> pesoSemana(sem) }
                val sumaActualPonderada = ((1..16).filter { sem -> sem <= 5 || (semanasEditadas[sem] == true) }).sumOf { sem -> notaSemanaValor(sem) * pesoSemana(sem) }
                val maxPosibleCurso = (sumaActualPonderada + pesoRestante * 20.0).coerceIn(0.0, 20.0)
                val yaNoAlcanzaAprobar = promProyectado < 13.0 && (semanasActivasCount == 16 || maxPosibleCurso < 13.0)

                val targetColor = when {
                    promProyectado >= metaObjetivo -> Color(0xFF2E7D32)
                    promProyectado >= 13.0 -> Color(0xFFEF6C00)
                    else -> Color(0xFFC62828)
                }
                val colorEstado by animateColorAsState(
                    targetValue = targetColor,
                    animationSpec = tween(250),
                    label = "estado"
                )
                val progresoAnimado by animateFloatAsState(
                    targetValue = (promProyectado / 20.0).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(350),
                    label = "progreso"
                )
                val tagEstado = when {
                    promProyectado >= metaObjetivo -> if (modoBecado) "BECA OK" else "MÉRITO"
                    promProyectado >= 13.0 -> "APROBADO"
                    yaNoAlcanzaAprobar -> "REPROBADO"
                    else -> "RIESGO"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = curso.nombre,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "S1–S15: 5% · S16: 25% · Activas: $semanasActivasCount/16 sem · Mín: ${String.format(Locale.US, "%.1f", minAprobar)}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = colorEstado.copy(alpha = 0.13f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", promProyectado)} • $tagEstado",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colorEstado,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progresoAnimado)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colorEstado)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Cronograma 16 Semanas · S1–S5 Cerradas 🔒 | S6–S16 Editables (S16 = 25%)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            (1..8).forEach { sem ->
                                CajitaSemana(
                                    curso = curso,
                                    sem = sem,
                                    notasSemanas = notasSemanas,
                                    semanasEditadas = semanasEditadas,
                                    onSemanaEditada = { s, nueva ->
                                        notasSemanas[s] = nueva
                                        semanasEditadas[s] = true
                                        onNotaSimuladaChange(curso.nombre, calcularPromedioSemanas().toFloat())
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            (9..16).forEach { sem ->
                                CajitaSemana(
                                    curso = curso,
                                    sem = sem,
                                    notasSemanas = notasSemanas,
                                    semanasEditadas = semanasEditadas,
                                    onSemanaEditada = { s, nueva ->
                                        notasSemanas[s] = nueva
                                        semanasEditadas[s] = true
                                        onNotaSimuladaChange(curso.nombre, calcularPromedioSemanas().toFloat())
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onExportarPdfClick,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF002B49)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("📄 Constancia PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onExportarCsvClick,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                border = BorderStroke(1.dp, Color(0xFF0277BD)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("📊 Excel (.CSV)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
            }
        }
    }
}

@Composable
fun CajitaNota(
    etiqueta: String,
    valorInicial: Float,
    bloqueada: Boolean,
    onValorChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var texto by remember(valorInicial, bloqueada) {
        mutableStateOf(
            if (valorInicial % 1f == 0f) valorInicial.toInt().toString()
            else String.format(Locale.US, "%.1f", valorInicial)
        )
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = etiqueta,
            fontSize = 9.sp,
            maxLines = 1,
            fontWeight = FontWeight.SemiBold,
            color = if (bloqueada) Color(0xFF64748B) else Color(0xFF0277BD)
        )
        Surface(
            color = if (bloqueada) Color(0xFFF1F5F9) else Color.White,
            border = BorderStroke(1.dp, if (bloqueada) Color(0xFFCBD5E1) else Color(0xFF0277BD)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (bloqueada) {
                    Text(
                        text = "🔒$texto",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569),
                        maxLines = 1
                    )
                } else {
                    BasicTextField(
                        value = texto,
                        onValueChange = { raw ->
                            val limpio = raw.filter { it.isDigit() || it == '.' }
                            if (limpio.count { it == '.' } <= 1) {
                                texto = limpio
                                limpio.toFloatOrNull()?.let { nota ->
                                    onValorChange(nota.coerceIn(0f, 20f))
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CajitaSemana(
    curso: CursoResumenSimulacion,
    sem: Int,
    notasSemanas: Map<Int, Float>,
    semanasEditadas: Map<Int, Boolean>,
    onSemanaEditada: (Int, Float) -> Unit,
    modifier: Modifier
) {
    val bloqueada = sem <= 5
    val valorFijo = if (sem <= 3) curso.nota1.toFloat() else curso.nota2.toFloat()
    CajitaNota(
        etiqueta = if (sem == 16) "S16*" else "S$sem",
        valorInicial = if (bloqueada) valorFijo else (notasSemanas[sem] ?: 0f),
        bloqueada = bloqueada,
        onValorChange = { nueva ->
            if (!bloqueada) {
                onSemanaEditada(sem, nueva)
            }
        },
        modifier = modifier
    )
}
