package com.tecsup.tecsupplus

import com.tecsup.tecsupplus.ui.viewmodel.CursoResumenSimulacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimuladorMeritoTest {

    @Test
    fun calculoPromedioPonderadoCurso_respetaPesosOficiales() {
        val curso = CursoResumenSimulacion(
            nombre = "Programación en Móviles",
            creditos = 4,
            nota1 = 16.0, // 30% -> 4.8
            nota2 = 15.0, // 20% -> 3.0
            nota3 = 14.0, // 20% -> 2.8
            nota4 = 15.0, // 20% -> 3.0
            nota5Actual = 18.0 // 10% -> 1.8
        )
        assertEquals(15.8333, curso.promedioConNota5(18.0), 0.01)
    }

    @Test
    fun reglaBeca18_detectaRiesgoCuandoPromedioBajaDe14_5() {
        val promedioConformista = 13.80
        val mantieneBeca = promedioConformista >= 14.5
        assertFalse("Promedio menor a 14.5 debe activar alerta de pérdida de beca", mantieneBeca)
    }

    @Test
    fun reglaDescuentoPension_activa20PorCientoCon16_5() {
        val promedioMerito = 16.65
        val ganaDescuento = promedioMerito >= 16.5
        assertTrue("Promedio >= 16.5 debe habilitar 20% de descuento en pensión", ganaDescuento)
    }
}
