package com.tecsup.tecsupplus.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import com.tecsup.tecsupplus.data.local.UsuarioEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import kotlin.math.ceil

data class CursoResumenSimulacion(
    val nombre: String,
    val creditos: Int,
    val nota1: Double,
    val nota2: Double,
    val nota3: Double,
    val nota4: Double,
    val nota5Actual: Double
) {
    // Pesos oficiales: 30% + 20% + 20% + 20% + 10%
    fun promedioConNota5(n5Simulada: Double): Double =
        nota1 * 0.30 + nota2 * 0.20 + nota3 * 0.20 + nota4 * 0.20 + n5Simulada * 0.10

    fun notaMinimaRequeridaEnFinal(meta: Double = 13.0): Double {
        val acumulado80 = nota1 * 0.30 + nota2 * 0.20 + nota3 * 0.20 + nota4 * 0.20
        return ((meta - acumulado80) / 0.10).coerceIn(0.0, 25.0)
    }
}

data class CuotaPensionItem(
    val numero: Int,
    val concepto: String,
    val vencimiento: String,
    val montoSoles: Double,
    val pagada: Boolean
)

data class ConsolidadoUiState(
    val cursos: List<CursoResumenSimulacion> = emptyList(),
    val notasSimuladasMap: Map<String, Float> = emptyMap(),
    val cuotasPension: List<CuotaPensionItem> = listOf(
        CuotaPensionItem(1, "Matrícula + Cuota 1 (Agosto)", "15 Ago 2026", 890.00, true),
        CuotaPensionItem(2, "Cuota 2 (Septiembre)", "15 Sep 2026", 850.00, true),
        CuotaPensionItem(3, "Cuota 3 (Octubre)", "15 Oct 2026", 850.00, true),
        CuotaPensionItem(4, "Cuota 4 (Noviembre - Actual)", "30 Nov 2026", 850.00, false),
        CuotaPensionItem(5, "Cuota 5 (Diciembre - Programada)", "20 Dic 2026", 850.00, false)
    )
)

class ConsolidadoViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ConsolidadoUiState())
    val uiState: StateFlow<ConsolidadoUiState> = _uiState.asStateFlow()

    fun cargarCursosParaSimulacion(lista: List<CursoResumenSimulacion>) {
        if (_uiState.value.cursos.map { it.nombre } != lista.map { it.nombre } || _uiState.value.cursos.isEmpty()) {
            val inicial = lista.associate { it.nombre to it.nota5Actual.toFloat() }
            _uiState.update { it.copy(cursos = lista, notasSimuladasMap = inicial) }
        }
    }

    fun actualizarNotaSimulada(nombreCurso: String, nuevaNota5: Float) {
        _uiState.update { state ->
            val mapa = state.notasSimuladasMap.toMutableMap()
            mapa[nombreCurso] = nuevaNota5.coerceIn(0f, 20f)
            state.copy(notasSimuladasMap = mapa)
        }
    }

    fun simularConformismo13() {
        val mapa13 = _uiState.value.cursos.associate { it.nombre to 13.0f }
        _uiState.update { it.copy(notasSimuladasMap = mapa13) }
    }

    fun generarYCompartirPdf(context: Context, user: UsuarioEntity) {
        try {
            val pdf = android.graphics.pdf.PdfDocument()
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val paintHeader = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(0, 43, 73)
                style = android.graphics.Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 110f, paintHeader)

            val paintTitle = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 20f
                isFakeBoldText = true
            }
            val paintSub = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 213, 79)
                textSize = 12f
                isFakeBoldText = true
            }
            canvas.drawText("TECSUP CAMPUS AREQUIPA", 40f, 48f, paintTitle)
            canvas.drawText("CONSTANCIA DE RENDIMIENTO Y PROYECCIÓN ACADÉMICA 2026-2", 40f, 75f, paintSub)

            val paintBody = android.graphics.Paint().apply {
                color = android.graphics.Color.BLACK
                textSize = 12f
            }
            val paintBold = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(0, 43, 73)
                textSize = 13f
                isFakeBoldText = true
            }

            var y = 145f
            canvas.drawText("Estudiante: ${user.nombreCompleto}", 40f, y, paintBold); y += 22f
            canvas.drawText("Carrera: ${user.carrera ?: "Ingeniería de Software"} | Sede: Arequipa", 40f, y, paintBody); y += 32f

            canvas.drawText("DETALLE DE CURSOS Y PROMEDIO PROYECTADO:", 40f, y, paintBold); y += 22f
            val state = _uiState.value
            var sumaPond = 0.0
            var totalCred = 0

            state.cursos.forEach { c ->
                val n5 = (state.notasSimuladasMap[c.nombre] ?: c.nota5Actual.toFloat()).toDouble()
                val prom = c.promedioConNota5(n5)
                sumaPond += prom * c.creditos
                totalCred += c.creditos
                val estado = if (prom >= 14.5) "MÉRITO / BECA OK" else if (prom >= 13.0) "APROBADO" else "RIESGO"
                canvas.drawText("• ${c.nombre} (${c.creditos} cr.) -> ${String.format(java.util.Locale.US, "%.2f", prom)} [$estado]", 45f, y, paintBody)
                y += 22f
            }

            val pondFinal = if (totalCred > 0) sumaPond / totalCred else 0.0
            y += 14f
            canvas.drawText("PROMEDIO PONDERADO PROYECTADO: ${String.format(java.util.Locale.US, "%.2f", pondFinal)}", 40f, y, paintBold); y += 22f

            val estatus = when {
                pondFinal >= 16.5 -> "QUINTO SUPERIOR • APTO 20% DESCUENTO PENSIÓN"
                pondFinal >= 15.0 -> "TERCIO SUPERIOR • APTO EMPLEABILIDAD TOP"
                pondFinal >= 14.5 -> "BECA ACTIVA PROTEGIDA (META ≥ 14.5)"
                pondFinal >= 13.0 -> "APROBADO AL LÍMITE (SIN INCENTIVOS DE MÉRITO)"
                else -> "EN RIESGO ACADÉMICO"
            }
            canvas.drawText("Estatus Institucional: $estatus", 40f, y, paintBold)

            pdf.finishPage(page)

            val file = File(context.cacheDir, "Constancia_Merito_TecsupPlus.pdf")
            file.outputStream().use { pdf.writeTo(it) }
            pdf.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir Constancia PDF"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun reiniciarSimulacion() {
        _uiState.update { state ->
            val reset = state.cursos.associate { it.nombre to it.nota5Actual.toFloat() }
            state.copy(notasSimuladasMap = reset)
        }
    }

    fun calcularPromedioPonderadoSimulado(): Pair<Double, Int> {
        val state = _uiState.value
        var suma = 0.0
        var totalCred = 0
        var aprobados = 0
        state.cursos.forEach { c ->
            val n5 = state.notasSimuladasMap[c.nombre]?.toDouble() ?: c.nota5Actual
            val prom = c.promedioConNota5(n5)
            suma += prom * c.creditos
            totalCred += c.creditos
            if (prom >= 13.0) aprobados += c.creditos
        }
        val ponderado = if (totalCred > 0) suma / totalCred else 0.0
        return ponderado to aprobados
    }

    fun generarYCompartirCsv(context: Context, user: UsuarioEntity) {
        val state = _uiState.value
        val csvContenido = buildString {
            appendLine("Estudiante,Carrera,Curso,Creditos,N1(30%),N2(20%),N3(20%),N4(20%),N5_Simulada(10%),Promedio_Final,Estado")
            state.cursos.forEach { c ->
                val n5 = state.notasSimuladasMap[c.nombre]?.toDouble() ?: c.nota5Actual
                val prom = c.promedioConNota5(n5)
                val estado = if (prom >= 13.0) "APROBADO" else "EN RIESGO"
                appendLine("\"${user.nombreCompleto}\",\"${user.carrera ?: "General"}\",\"${c.nombre}\",${c.creditos},${c.nota1},${c.nota2},${c.nota3},${c.nota4},${String.format("%.1f", n5)},${String.format("%.2f", prom)},$estado")
            }
        }

        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val csvFile = File(exportDir, "Consolidado_${user.username}_TecsupPlus.csv")
            csvFile.writeText(csvContenido, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Consolidado Académico CSV - ${user.nombreCompleto}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Exportar Consolidado Excel (.CSV)"))
        } catch (_: Exception) {
            // Fallback texto plano si FileProvider no está declarado aún
            val textIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, csvContenido)
            }
            context.startActivity(Intent.createChooser(textIntent, "Compartir Consolidado CSV"))
        }
    }
}