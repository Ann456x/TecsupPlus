package com.tecsup.tecsupplus.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapType
import com.tecsup.tecsupplus.data.local.UsuarioEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar
import kotlin.math.*

data class SectorCampusInfo(
    val numero: String,
    val titulo: String,
    val ambientes: String,
    val rx: Float,
    val ry: Float
)

data class ClaseProximaHorario(
    val curso: String,
    val docente: String,
    val correoDocente: String,
    val aula: String,
    val sectorNumero: String,
    val horaTexto: String,
    val minutosRestantes: Int
)

data class CampusMapUiState(
    val vistaExterior: Boolean = false,
    val gpsActivo: Boolean = false,
    val latitudGps: Double? = null,
    val longitudGps: Double? = null,
    val tipoMapaExterior: MapType = MapType.NORMAL,
    val proximaClase: ClaseProximaHorario = ClaseProximaHorario(
        curso = "Desarrollo de Aplicaciones Móviles",
        docente = "Ing. Carlos Mendoza",
        correoDocente = "cmendoza@tecsup.edu.pe",
        aula = "Lab. A205 (Pab. A)",
        sectorNumero = "9",
        horaTexto = "08:00 am",
        minutosRestantes = 15
    ),
    val sectorSeleccionado: SectorCampusInfo = sectoresOficialesTecsup.first { it.numero == "9" },
    val mostrarDialogoTardanza: Boolean = false
)

val sectoresOficialesTecsup = listOf(
    SectorCampusInfo("1", "Edificio Administrativo", "Promoción y Desarrollo Empresarial, Atención al cliente, Oficina Crédito y Cobranza, Tesorería", 0.76f, 0.85f),
    SectorCampusInfo("2", "Dirección General", "Dirección General, Oficinas Administrativas, Contabilidad", 0.68f, 0.86f),
    SectorCampusInfo("3", "Oficina de Consultoría", "Oficina de Consultoría Empresarial y Proyectos", 0.61f, 0.88f),
    SectorCampusInfo("4", "Aulas D / Tópico", "Aulas D1 Conversa y Psicología, CDP, D2 Aula Lototo, D4 Tópico y Lactario", 0.44f, 0.69f),
    SectorCampusInfo("5", "Logística / Sub Estación", "Oficina de Logística, Sub Estación Eléctrica, Depósito General", 0.25f, 0.56f),
    SectorCampusInfo("6", "Pabellón R", "Aulas R1 - R6 (Dpto. Estudios Generales)", 0.22f, 0.37f),
    SectorCampusInfo("7", "Auditorio Principal", "Auditorio Principal Tecsup Arequipa", 0.23f, 0.26f),
    SectorCampusInfo("8.1", "Comedor Institucional", "Comedor Central (Dpto. Estudios Generales, Minería y Procesos Químico-Metalúrgicos)", 0.49f, 0.75f),
    SectorCampusInfo("8.2", "Cafetería Campus", "Cafetería (Tecnología Digital y Gestión)", 0.39f, 0.27f),
    SectorCampusInfo("9", "Pabellón A", "Biblioteca / A106-A109, Aulas A101-A114, Aulas A202-A214, Aulas A301-A314, Centro de Seguridad 201", 0.70f, 0.77f),
    SectorCampusInfo("10", "Pabellón B", "Aulas B101-B104, Aulas B201-B204, Aulas B301-B304, Auditorio 2 Primer piso, Calidad e Innovación Educativa TI 3er piso", 0.48f, 0.89f),
    SectorCampusInfo("11", "Pabellón C", "Aulas C2-C6, Lab C1 Hidrometalurgia, C3 Geomecánica, OEP Simuladores C4-C5, Prácticas y Pasantías", 0.52f, 0.53f),
    SectorCampusInfo("12", "Pabellón G (Dirección)", "Dirección Académica", 0.61f, 0.50f),
    SectorCampusInfo("13", "Pabellón G (Aulas)", "Aulas G1 - G11", 0.60f, 0.41f),
    SectorCampusInfo("14", "Pabellón E (Talleres)", "Talleres E1 - E8", 0.41f, 0.46f),
    SectorCampusInfo("15", "Pabellón E (Electrónica)", "Electricidad y Electrónica, Sala de Profesores", 0.60f, 0.37f),
    SectorCampusInfo("16", "Pabellón M (Mecánica)", "Departamento de Mecánica, Sala de Profesores, Miller, Laboratorio de Procesos de Minerales", 0.72f, 0.58f),
    SectorCampusInfo("17", "Talleres de Mecánica", "Talleres de Mecánica M1-M6, M12-M13", 0.72f, 0.46f),
    SectorCampusInfo("18", "Fab Lab / Talleres M9-M11", "Talleres de Mecánica Fab Lab M9-M11, E9-E10", 0.62f, 0.26f),
    SectorCampusInfo("19", "Talleres THINK BIG", "Talleres THINK BIG (M7 - M8)", 0.76f, 0.33f),
    SectorCampusInfo("20", "Pabellón F", "Espacios colaborativos, Aulas 101-106, Aulas 201-206", 0.43f, 0.90f)
)

class CampusMapViewModel : ViewModel() {
    val tecsupLat = -16.4312
    val tecsupLon = -71.5194
    val tecsupLatLng = LatLng(tecsupLat, tecsupLon)

    private val _uiState = MutableStateFlow(CampusMapUiState())
    val uiState: StateFlow<CampusMapUiState> = _uiState.asStateFlow()

    fun inicializarParaUsuario(user: UsuarioEntity) {
        val proxima = calcularProximaClase(user)
        val sector = sectoresOficialesTecsup.firstOrNull { it.numero == proxima.sectorNumero }
            ?: sectoresOficialesTecsup.first()
        _uiState.update {
            it.copy(proximaClase = proxima, sectorSeleccionado = sector)
        }
    }

    fun cambiarVistaExterior(exterior: Boolean) {
        _uiState.update { it.copy(vistaExterior = exterior) }
    }

    fun cambiarTipoMapa(tipo: MapType) {
        _uiState.update { it.copy(tipoMapaExterior = tipo) }
    }

    fun seleccionarSector(sector: SectorCampusInfo) {
        _uiState.update { it.copy(sectorSeleccionado = sector) }
    }

    fun seleccionarSectorPorToque(rx: Float, ry: Float) {
        val masCercano = sectoresOficialesTecsup.minByOrNull {
            hypot((it.rx - rx).toDouble(), (it.ry - ry).toDouble())
        }
        if (masCercano != null && hypot((masCercano.rx - rx).toDouble(), (masCercano.ry - ry).toDouble()) < 0.11) {
            seleccionarSector(masCercano)
        }
    }

    fun setGpsActivo(activo: Boolean) {
        _uiState.update {
            it.copy(
                gpsActivo = activo,
                latitudGps = if (activo) it.latitudGps else null,
                longitudGps = if (activo) it.longitudGps else null
            )
        }
    }

    fun actualizarCoordenadasGps(lat: Double, lon: Double) {
        _uiState.update { it.copy(latitudGps = lat, longitudGps = lon) }
    }

    fun abrirDialogoTardanza(mostrar: Boolean) {
        _uiState.update { it.copy(mostrarDialogoTardanza = mostrar) }
    }

    fun calcularRutaUsuario(): Triple<LatLng, Double, Int> {
        val state = _uiState.value
        val lat = state.latitudGps
        val lon = state.longitudGps
        val gpsEnArequipa = state.gpsActivo && lat != null && lon != null &&
            calcularDistanciaKm(lat, lon, tecsupLat, tecsupLon) < 50.0

        val origen = if (gpsEnArequipa && lat != null && lon != null) {
            LatLng(lat, lon)
        } else {
            LatLng(-16.422704, -71.530830) // Parque Lambramani / Av. Dolores
        }
        val distKm = calcularDistanciaKm(origen.latitude, origen.longitude, tecsupLat, tecsupLon)
        val minsViaje = ((distKm * 3.4).roundToInt()).coerceAtLeast(4)
        return Triple(origen, distKm, minsViaje)
    }

    fun calcularDistanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun calcularProximaClase(user: UsuarioEntity): ClaseProximaHorario {
        val cal = Calendar.getInstance()
        val dowCal = cal.get(Calendar.DAY_OF_WEEK)
        val diaIdxActual = when (dowCal) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        val minActual = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val minSemanaActual = diaIdxActual * 1440 + minActual

        fun diaAIndice(dia: String): Int = when {
            dia.contains("Lunes", true) -> 0
            dia.contains("Martes", true) -> 1
            dia.contains("Miércoles", true) || dia.contains("Miercoles", true) -> 2
            dia.contains("Jueves", true) -> 3
            dia.contains("Viernes", true) -> 4
            dia.contains("Sábado", true) || dia.contains("Sabado", true) -> 5
            else -> 0
        }

        fun horaAMinutos(hora: String): Int {
            val limpio = hora.trim().lowercase()
            val esPm = limpio.contains("pm")
            val partes = limpio.replace("am", "").replace("pm", "").trim().split(":")
            var h = partes.getOrNull(0)?.trim()?.toIntOrNull() ?: 8
            val m = partes.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
            if (esPm && h < 12) h += 12
            if (!esPm && h == 12) h = 0
            return h * 60 + m
        }

        val cursosUsuario = com.tecsup.tecsupplus.ui.view.obtenerCursosParaUsuario(user)
        if (cursosUsuario.isNotEmpty()) {
            val candidato = cursosUsuario.map { curso ->
                val dIdx = diaAIndice(curso.diaClase)
                val minCurso = horaAMinutos(curso.horaClase)
                val minSemanaCurso = dIdx * 1440 + minCurso
                var diff = minSemanaCurso - minSemanaActual
                if (diff <= 0) diff += 7 * 1440
                Triple(curso, diff, dIdx == diaIdxActual && minCurso > minActual)
            }.minByOrNull { it.second }!!

            val cursoElegido = candidato.first
            val diffMins = candidato.second
            val esHoy = candidato.third
            val sectorCalc = when {
                cursoElegido.aulaDocente.contains("Pab. C", true) || cursoElegido.carreraAsociada.equals("MINAS", true) -> "11"
                cursoElegido.aulaDocente.contains("Pab. B", true) -> "10"
                else -> "9"
            }
            val correoCalc = cursoElegido.docenteAsignado.lowercase()
                .replace("ing. ", "").replace("mg. ", "").replace("dr. ", "")
                .trim().replace(" ", ".") + "@tecsup.edu.pe"
            val textoHora = if (esHoy) "Hoy · ${cursoElegido.horaClase}" else "${cursoElegido.diaClase} · ${cursoElegido.horaClase}"
            return ClaseProximaHorario(
                curso = cursoElegido.nombre,
                docente = cursoElegido.docenteAsignado,
                correoDocente = correoCalc,
                aula = cursoElegido.aulaDocente,
                sectorNumero = sectorCalc,
                horaTexto = textoHora,
                minutosRestantes = diffMins
            )
        }
        return ClaseProximaHorario("Sin clases programadas", user.nombreCompleto, "${user.username}@tecsup.edu.pe", "Campus Arequipa", "9", "Sin horario", 0)
    }
}
