package com.tecsup.tecsupplus

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.tecsup.tecsupplus.ui.components.SimuladorNotasCard
import com.tecsup.tecsupplus.ui.viewmodel.CursoResumenSimulacion
import org.junit.Rule
import org.junit.Test

class SimuladorNotasComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun simuladorNotasCard_muestraCursoEnPantalla() {
        val cursosPrueba = listOf(
            CursoResumenSimulacion(
                nombre = "Programación en Móviles",
                creditos = 4,
                nota1 = 16.0,
                nota2 = 15.0,
                nota3 = 14.0,
                nota4 = 15.0,
                nota5Actual = 18.0
            )
        )

        composeTestRule.setContent {
            SimuladorNotasCard(
                cursos = cursosPrueba,
                notasSimuladasMap = mapOf("Programación en Móviles" to 18f),
                promedioPonderado = 15.83,
                creditosAprobados = 4,
                totalCreditos = 4,
                onNotaSimuladaChange = { _, _ -> },
                onResetSimulacion = {},
                onExportarCsvClick = {}
            )
        }

        composeTestRule
            .onNodeWithText("Programación en Móviles", substring = true)
            .assertIsDisplayed()
    }
}
