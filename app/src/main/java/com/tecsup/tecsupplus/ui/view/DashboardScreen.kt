package com.tecsup.tecsupplus.ui.view


import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.tecsup.tecsupplus.data.local.AppDatabase
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.tecsupplus.ui.components.GuiaPensionesCard
import com.tecsup.tecsupplus.ui.components.SimuladorNotasCard
import com.tecsup.tecsupplus.ui.viewmodel.ConsolidadoViewModel
import com.tecsup.tecsupplus.ui.viewmodel.CursoResumenSimulacion
import com.tecsup.tecsupplus.data.local.RegistroAsistenciaPersistenteEntity
import com.tecsup.tecsupplus.data.local.RegistroNotaPersistenteEntity
import com.tecsup.tecsupplus.data.repository.TecsupRepository
import com.tecsup.tecsupplus.util.NotificationHelper
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.tecsupplus.BuildConfig
import com.tecsup.tecsupplus.data.local.UsuarioEntity
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlumnoAsistenciaState(val nombreAlumno: String, estadoInicial: String) {
    var estado by mutableStateOf(estadoInicial)
}

data class AsistenciaDetalleModel(
    val codigo: String,
    val curso: String,
    val carreraAsociada: String,
    val docenteAsignado: String,
    var porcentaje: String,
    val historialAlumnos: MutableMap<String, SnapshotStateList<AlumnoAsistenciaState>>
)

class AlumnoCalificacionState(
    val nombreAlumno: String,
    n1: Double,
    n2: Double,
    n3: Double,
    n4: Double,
    n5: Double
) {
    var nota1 by mutableStateOf(n1)
    var nota2 by mutableStateOf(n2)
    var nota3 by mutableStateOf(n3)
    var nota4 by mutableStateOf(n4)
    var nota5 by mutableStateOf(n5)

    fun calcularPromedioFinal(): Double {
        return (nota1 * 0.30) + (nota2 * 0.20) + (nota3 * 0.20) + (nota4 * 0.20) + (nota5 * 0.10)
    }
}

data class CalificacionCursoModel(
    val curso: String,
    val codigo: String,
    val carreraAsociada: String,
    val docenteAsignado: String,
    val formula: String,
    val alumnosCalificaciones: SnapshotStateList<AlumnoCalificacionState>
)

data class CursoInscritoModel(val nombre: String, val codigo: String, val seccion: String, val detalle: String, val carreraAsociada: String, val docenteAsignado: String, val wppGroup: String, val horaClase: String, val diaClase: String, val aulaDocente: String)
data class HorarioOverride(val diaClase: String, val horaClase: String, val aulaDocente: String)
val horariosPersonalizadosAdmin = androidx.compose.runtime.mutableStateMapOf<String, HorarioOverride>()
data class ClaseDiaModel(val hora: String, val curso: String, val aulaDocente: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(user: UsuarioEntity, onLogout: () -> Unit) {
    var selectedTabByName by remember { mutableStateOf("Situación actual del estudiante") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    val tecsupPrimary = Color(0xFF0277BD)

    val menuItems = listOf(
        "Situación actual del estudiante" to Icons.Default.Home,
        "Inscripción de Cursos" to Icons.Default.Info,
        "Horario de Clases" to Icons.Default.DateRange,
        "Asistencias (Semana 6)" to Icons.Default.CheckCircle,
        "Calificaciones (Detalladas)" to Icons.Default.Star,
        "Mapa del Campus (Arequipa)" to Icons.Default.LocationOn,
        "Encuestas" to Icons.Default.List,
        "Asistente IA (Gemini)" to Icons.Default.Send,
        "Perfil y Ayuda" to Icons.Default.Person
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .background(tecsupPrimary)
                        .padding(16.dp)
                ) {
                    Text(text = "Tecsup", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(text = "SEDE SUR - AREQUIPA", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    
                    Spacer(modifier = Modifier.height(20.dp))

                    menuItems.forEach { (title, icon) ->
                        val isSelected = selectedTabByName == title
                        NavigationDrawerItem(
                            icon = { Icon(icon, contentDescription = null, tint = if (isSelected) tecsupPrimary else Color.White) },
                            label = { 
                                Text(
                                    title, 
                                    color = if (isSelected) tecsupPrimary else Color.White, 
                                    fontSize = 13.sp, 
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ) 
                            },
                            selected = isSelected,
                            onClick = {
                                selectedTabByName = title
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = Color.White,
                                unselectedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cerrar Sesión", color = Color.White)
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                Surface(
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF001E36), Color(0xFF0277BD))
                                )
                            )
                    ) {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = "TecsupPlus Arequipa",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "${user.carrera ?: "Campus Sur"} • Semana 6 de 16",
                                        color = Color(0xFFBAE6FD),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menú", tint = Color.White)
                                }
                            },
                            actions = {
                                IconButton(onClick = { selectedTabByName = "Mapa del Campus (Arequipa)" }) {
                                    Icon(Icons.Default.LocationOn, contentDescription = "Mapa", tint = Color.White)
                                }
                                val iniciales = user.nombreCompleto
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercase() }
                                IconButton(onClick = { selectedTabByName = "Perfil y Ayuda" }) {
                                    Surface(
                                        color = Color.White,
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = iniciales.ifEmpty { "U" },
                                                color = Color(0xFF001E36),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                        )
                    }
                }
            },
            containerColor = Color(0xFFF1F5F9)
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                when (selectedTabByName) {
                    "Situación actual del estudiante" -> SituacionActualView(user, onIrACalificaciones = { selectedTabByName = "Calificaciones (Detalladas)" })
                    "Inscripción de Cursos" -> InscripcionCursosView(user)
                    "Horario de Clases" -> HorarioClasesView(user)
                    "Asistencias (Semana 6)" -> AsistenciasView(user)
                    "Calificaciones (Detalladas)" -> CalificacionesView(user)
                    "Mapa del Campus (Arequipa)" -> MapaCampusArequipaView(user)
                    "Encuestas" -> EncuestasView()
                    "Asistente IA (Gemini)" -> AsistenteIAView(user)
                    "Perfil y Ayuda" -> PerfilYAwardView(user)
                }
            }
        }
    }
}

fun esAdminGeneral(user: UsuarioEntity): Boolean {
    val rol = user.rol?.uppercase() ?: ""
    return rol == "ADMIN" || rol == "DIRECTOR"
}

fun esProfesorAdmin(user: UsuarioEntity): Boolean {
    val rol = user.rol?.uppercase() ?: ""
    return esAdminGeneral(user) || rol.contains("PROFESOR_ADMIN") || rol.contains("TUTOR")
}

fun esProfesorNormal(user: UsuarioEntity): Boolean {
    val rol = user.rol?.uppercase() ?: ""
    return !esProfesorAdmin(user) && (rol.contains("DOCENTE") || rol.contains("PROFESOR") || rol.contains("PROFE"))
}

fun obtenerTodosLosCursosInscritos(): List<CursoInscritoModel> {
    return listOf(
        // CARRERA: SOFTWARE (9 cursos -> 1 por cada docente regular de Software)
        CursoInscritoModel("Aplicaciones del Cálculo y Estadística", "C92317", "Sección: C21-2-G", "4 Créditos", "Software", "Ing. Ricardo Alonso Pimentel", "https://wa.me/51949263864?text=Grupo_Calculo", "10:20 am", "Martes", "Aula A405"),
        CursoInscritoModel("Construcción y Pruebas de Software", "C66527", "Sección: C24-4-A", "5 Créditos", "Software", "Ing. Valeria Nicole Huertas", "https://wa.me/51949263864?text=Grupo_Construccion", "04:20 pm", "Lunes", "Aula A408 - Pabellón Tecnológico"),
        CursoInscritoModel("Ingeniería de Requerimientos y Diseño de Software", "C66538", "Sección: C24-3-B", "4 Créditos", "Software", "Ing. Gabriel Esteban Navarro", "https://wa.me/51949263864?text=Grupo_Requerimientos", "10:20 am", "Jueves", "Aula B301"),
        CursoInscritoModel("Investigación e Innovación Tecnológica", "C34327", "Sección: C24-4-A", "4 Créditos", "Software", "Ing. Andrea Jimena Salazar", "https://wa.me/51949263864?text=Grupo_Investigacion", "02:00 pm", "Viernes", "Aula A405"),
        CursoInscritoModel("Programación en Móviles", "C66541", "Sección: C24-4-A", "5 Créditos", "Software", "Ing. Marco Antonio Becerra", "https://wa.me/51949263864?text=Grupo_Moviles", "06:50 pm", "Lunes", "Lab Mecánica de Rocas"),
        CursoInscritoModel("Experiencias Formativas en Situaciones Reales de Trabajo 4", "C84475", "Sección: C24-4-A", "3 Créditos", "Software", "Ing. Daniel Alejandro León", "https://wa.me/51949263864?text=Grupo_EFRT4", "12:10 pm", "Miércoles", "Lab Mecánica de Rocas"),
        CursoInscritoModel("Tutoría 4", "C84474", "Sección: C21-4-H", "3 Créditos", "Software", "Ing. Karina Lizeth Ramos", "https://wa.me/51949263864?text=Grupo_Tutoria", "09:00 am", "Sábado", "Aula C102"),
        CursoInscritoModel("Arquitectura de Software en la Nube", "C66550", "Sección: C24-4-B", "4 Créditos", "Software", "Ing. Eduardo José Pastor", "https://wa.me/51949263864?text=Grupo_Nube", "08:00 am", "Jueves", "Aula A406"),
        CursoInscritoModel("Seguridad y Calidad de Software", "C66552", "Sección: C24-4-B", "4 Créditos", "Software", "Ing. Tatiana Marisol Cárdenas", "https://wa.me/51949263864?text=Grupo_Calidad", "03:40 pm", "Viernes", "Aula B204"),

        // CARRERA: MINAS (9 cursos -> 1 por cada docente regular de Minas)
        CursoInscritoModel("Geomecánica Aplicada a Minería", "M24-11021", "Sección: M24-4-A", "5 Créditos", "Minas", "Ing. Luis Alberto Mendoza", "https://wa.me/51949263864?text=Grupo_Geomecanica_Minas", "12:10 pm", "Martes", "Aula B301"),
        CursoInscritoModel("Perforación y Voladura de Rocas", "M24-11022", "Sección: M24-4-A", "4 Créditos", "Minas", "Ing. Mario Fernando Vargas", "https://wa.me/51949263864?text=Grupo_Perforacion_Minas", "04:20 pm", "Lunes", "Aula A408"),
        CursoInscritoModel("Planeamiento de Mina Tajo Abierto", "M24-11023", "Sección: M24-4-A", "4 Créditos", "Minas", "Ing. Sofía Lucía Rojas", "https://wa.me/51949263864?text=Grupo_Planeamiento_Minas", "10:20 am", "Martes", "Aula A405"),
        CursoInscritoModel("Seguridad y Salud Ocupacional Minera", "M24-11024", "Sección: M24-4-A", "3 Créditos", "Minas", "Ing. David Ernesto Cáceres", "https://wa.me/51949263864?text=Grupo_Seguridad_Minas", "08:00 am", "Miércoles", "Aula M101"),
        CursoInscritoModel("Ventilación y Servicios Auxiliares de Mina", "M24-11025", "Sección: M24-4-B", "4 Créditos", "Minas", "Ing. Claudia Milagros Medina", "https://wa.me/51949263864?text=Grupo_Ventilacion_Minas", "02:00 pm", "Jueves", "Aula M102"),
        CursoInscritoModel("Procesamiento de Minerales y Metalurgia", "M24-11026", "Sección: M24-4-B", "5 Créditos", "Minas", "Ing. Jorge Luis Paredes", "https://wa.me/51949263864?text=Grupo_Metalurgia", "10:20 am", "Viernes", "Lab Metalurgia"),
        CursoInscritoModel("Topografía y Geodesia Minera", "M24-11027", "Sección: M24-4-B", "4 Créditos", "Minas", "Ing. Victor Manuel Silva", "https://wa.me/51949263864?text=Grupo_Topografia", "08:00 am", "Martes", "Campo Topografía"),
        CursoInscritoModel("Estimación de Recursos y Reservas", "M24-11028", "Sección: M24-4-B", "4 Créditos", "Minas", "Ing. Rosa Elena Morales", "https://wa.me/51949263864?text=Grupo_Recursos", "04:20 pm", "Miércoles", "Aula M201"),
        CursoInscritoModel("Maquinaria y Transporte Minero", "M24-11029", "Sección: M24-4-B", "3 Créditos", "Minas", "Ing. Carlos Alberto Castro", "https://wa.me/51949263864?text=Grupo_Maquinaria", "09:00 am", "Sábado", "Taller Equipo Pesado"),

        // CARRERA: VIDEOJUEGOS (9 cursos -> 1 por cada docente regular de Videojuegos)
        CursoInscritoModel("Diseño de Niveles y Gameplay 3D", "V24-55011", "Sección: V24-4-A", "5 Créditos", "Videojuegos", "Ing. Bruno Alonso Morales", "https://wa.me/51949263864?text=Grupo_Niveles_3D", "12:10 pm", "Martes", "Aula B301"),
        CursoInscritoModel("Programación de Shaders en Unreal", "V24-55012", "Sección: V24-4-A", "5 Créditos", "Videojuegos", "Ing. Camila Alejandra Vega", "https://wa.me/51949263864?text=Grupo_Shaders_Unreal", "04:20 pm", "Lunes", "Aula A408"),
        CursoInscritoModel("Inteligencia Artificial para Videojuegos", "V24-55013", "Sección: V24-4-A", "4 Créditos", "Videojuegos", "Ing. Diego Alonso Torres", "https://wa.me/51949263864?text=Grupo_IA_Videojuegos", "10:20 am", "Martes", "Aula A405"),
        CursoInscritoModel("Modelado Orgánico ZBrush Avanzado", "V24-55014", "Sección: V24-4-A", "4 Créditos", "Videojuegos", "Ing. Fiorella Nicole Meléndez", "https://wa.me/51949263864?text=Grupo_ZBrush", "02:00 pm", "Jueves", "Lab VFX"),
        CursoInscritoModel("Física y Matemáticas para Motores 3D", "V24-55015", "Sección: V24-4-B", "4 Créditos", "Videojuegos", "Ing. Alonso Javier Paredes", "https://wa.me/51949263864?text=Grupo_Fisica3D", "08:00 am", "Miércoles", "Lab Motores 3D"),
        CursoInscritoModel("Animación Rigging y Motion Capture", "V24-55016", "Sección: V24-4-B", "4 Créditos", "Videojuegos", "Ing. Sebastián Enrique Ramos", "https://wa.me/51949263864?text=Grupo_Mocap", "02:00 pm", "Viernes", "Estudio Mocap"),
        CursoInscritoModel("Diseño Sonoro y Audio Interactivo", "V24-55017", "Sección: V24-4-B", "3 Créditos", "Videojuegos", "Ing. Lucía Fernanda Castillo", "https://wa.me/51949263864?text=Grupo_Audio", "10:20 am", "Jueves", "Lab Multimedia"),
        CursoInscritoModel("Interfaz de Usuario (UI/UX) en Videojuegos", "V24-55018", "Sección: V24-4-B", "5 Créditos", "Videojuegos", "Ing. Rodrigo Andrés Silva", "https://wa.me/51949263864?text=Grupo_Multiplayer", "04:20 pm", "Miércoles", "Lab Redes Gaming"),
        CursoInscritoModel("Arte Conceptual y Texturizado PBR", "V24-55019", "Sección: V24-4-B", "4 Créditos", "Videojuegos", "Ing. Melissa Alejandra Flores", "https://wa.me/51949263864?text=Grupo_ArtePBR", "09:00 am", "Sábado", "Lab Diseño Digital")
    ).map { curso ->
        val custom = horariosPersonalizadosAdmin[curso.codigo]
        if (custom != null) {
            curso.copy(
                diaClase = custom.diaClase,
                horaClase = custom.horaClase,
                aulaDocente = custom.aulaDocente
            )
        } else curso
    }
}

fun obtenerAlumnosPorCurso(codigoCurso: String, carrera: String): List<String> {
    return when (codigoCurso) {
        // SOFTWARE: cada curso tiene su propio grupo de alumnos matriculados
        "C92317" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        "C66527" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        "C66538" -> listOf("Jhosep Sebastian Mamani", "Gianfranco Vargas", "Daniela Condori")
        "C34327" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        "C66541" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        "C84475" -> listOf("Jhosep Sebastian Mamani", "Andrés Felipe Huamán", "Sofía Ramos")
        "C84474" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        "C66550" -> listOf("Jhosep Sebastian Mamani", "Chrona Ruiz", "Andrés Felipe Huamán")
        "C66552" -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")

        // MINAS: cada curso tiene su propio grupo de alumnos matriculados
        "M24-11021" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
        "M24-11022" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
        "M24-11023" -> listOf("Luciana Belén Valdivia", "Diego Armando Condori", "Kevin Ticona")
        "M24-11024" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
        "M24-11025" -> listOf("Luciana Belén Valdivia", "Valeria Choque", "Kevin Ticona")
        "M24-11026" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
        "M24-11027" -> listOf("Luciana Belén Valdivia", "Brayan Mamani", "Paola Quispe")
        "M24-11028" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
        "M24-11029" -> listOf("Luciana Belén Valdivia", "Diego Armando Condori", "Brayan Mamani")

        // VIDEOJUEGOS: cada curso tiene su propio grupo de alumnos matriculados
        "V24-55011" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
        "V24-55012" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
        "V24-55013" -> listOf("Ariana Nicole Sotomayor", "Camila Torres", "Gabriel Mendoza", "Matías Alejandro Benavides")
        "V24-55014" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
        "V24-55015" -> listOf("Ariana Nicole Sotomayor", "Ariana Nicole Sotomayor", "Gabriel Mendoza")
        "V24-55016" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
        "V24-55017" -> listOf("Ariana Nicole Sotomayor", "Renato Paredes", "Gabriel Mendoza")
        "V24-55018" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
        "V24-55019" -> listOf("Ariana Nicole Sotomayor", "Camila Torres", "Renato Paredes")

        else -> when (carrera.uppercase()) {
            "MINAS" -> listOf("Franco Alessandro Zúñiga", "Luciana Belén Valdivia")
            "VIDEOJUEGOS" -> listOf("Matías Alejandro Benavides", "Ariana Nicole Sotomayor")
            else -> listOf("Mateo Alejandro Quispe", "Jhosep Sebastian Mamani")
        }
    }
}

fun obtenerCursosParaUsuario(user: UsuarioEntity): List<CursoInscritoModel> {
    val todos = obtenerTodosLosCursosInscritos()
    return when {
        // Admin general ve TODOS los cursos de TODAS las carreras
        esAdminGeneral(user) -> todos

        // Profesor Admin ve TODOS los cursos de SU carrera
        esProfesorAdmin(user) -> {
            if (user.carrera.isNullOrBlank()) todos
            else todos.filter { it.carreraAsociada.equals(user.carrera, ignoreCase = true) }
        }

        // Profesor Normal ve SOLO su(s) curso(s) asignado(s)
        esProfesorNormal(user) -> {
            val cursosCarrera = if (user.carrera.isNullOrBlank()) todos
            else todos.filter { it.carreraAsociada.equals(user.carrera, ignoreCase = true) }

            val nombreUser = user.nombreCompleto.trim().uppercase()
            val porNombre = cursosCarrera.filter { curso ->
                val docente = curso.docenteAsignado.trim().uppercase()
                docente == nombreUser || docente.contains(nombreUser) || nombreUser.contains(docente)
            }
            if (porNombre.isNotEmpty()) {
                porNombre
            } else if (cursosCarrera.isNotEmpty()) {
                val numDocente = user.username.substringAfterLast("_").toIntOrNull() ?: 1
                val indice = (numDocente - 1).coerceAtLeast(0) % cursosCarrera.size
                listOf(cursosCarrera[indice])
            } else {
                emptyList()
            }
        }

        // Estudiante ve SOLO los cursos de su carrera donde está matriculado
        else -> {
            val cursosCarrera = if (user.carrera.isNullOrBlank()) todos
            else todos.filter { it.carreraAsociada.equals(user.carrera, ignoreCase = true) }

            val matriculados = cursosCarrera.filter { curso ->
                val lista = obtenerAlumnosPorCurso(curso.codigo, curso.carreraAsociada)
                lista.any { alumno ->
                    alumno.equals(user.nombreCompleto, ignoreCase = true) ||
                    user.nombreCompleto.contains(alumno, ignoreCase = true) ||
                    alumno.contains(user.nombreCompleto, ignoreCase = true)
                }
            }
            matriculados.ifEmpty { cursosCarrera }
        }
    }
}

val globalAsistenciasMap = mutableMapOf<String, AsistenciaDetalleModel>()
val globalCalificacionesMap = mutableMapOf<String, CalificacionCursoModel>()

fun obtenerAsistenciasMemoria(user: UsuarioEntity): List<AsistenciaDetalleModel> {
    val cursosFiltrados = obtenerCursosParaUsuario(user)

    return cursosFiltrados.map { curso ->
        globalAsistenciasMap.getOrPut(curso.codigo) {
            val alumnosCurso = obtenerAlumnosPorCurso(curso.codigo, curso.carreraAsociada)
            val mapaHistorial = mutableMapOf<String, SnapshotStateList<AlumnoAsistenciaState>>()
            listOf("Semana 1", "Semana 2", "Semana 3", "Semana 4", "Semana 5", "Semana 6").forEach { sem ->
                val estados = alumnosCurso.map { alumno -> AlumnoAsistenciaState(alumno, "Presente") }.toMutableList()
                mapaHistorial[sem] = SnapshotStateList<AlumnoAsistenciaState>().apply { addAll(estados) }
            }
            AsistenciaDetalleModel(
                codigo = curso.codigo,
                curso = curso.nombre,
                carreraAsociada = curso.carreraAsociada,
                docenteAsignado = curso.docenteAsignado,
                porcentaje = "88%",
                historialAlumnos = mapaHistorial
            )
        }
    }
}

fun obtenerCalificacionesMemoria(user: UsuarioEntity): List<CalificacionCursoModel> {
    val cursosFiltrados = obtenerCursosParaUsuario(user)

    return cursosFiltrados.map { curso ->
        globalCalificacionesMap.getOrPut(curso.codigo) {
            val alumnosCurso = obtenerAlumnosPorCurso(curso.codigo, curso.carreraAsociada)
            val listaAlumnStates = alumnosCurso.map { alumno ->
                AlumnoCalificacionState(
                    nombreAlumno = alumno,
                    n1 = 15.0,
                    n2 = 16.0,
                    n3 = 14.5,
                    n4 = 17.0,
                    n5 = 15.5
                )
            }.let { SnapshotStateList<AlumnoCalificacionState>().apply { addAll(it) } }

            CalificacionCursoModel(
                curso = curso.nombre,
                codigo = curso.codigo,
                carreraAsociada = curso.carreraAsociada,
                docenteAsignado = curso.docenteAsignado,
                formula = "Teoría (30%) + Lab 1 (20%) + Parcial (20%) + Lab 2 (20%) + Examen (10%) = 100%",
                alumnosCalificaciones = listaAlumnStates
            )
        }
    }
}

@Composable
fun AsistenciasView(user: UsuarioEntity) {
    val context = LocalContext.current
    val repo = remember { TecsupRepository(context) }
    val scope = rememberCoroutineScope()

    var cursoExpandido by remember { mutableStateOf<String?>(null) }
    var semanaSeleccionada by remember { mutableStateOf("Semana 6") }
    var vistaHorizontalAsistencia by remember { mutableStateOf(false) }
    val listaAsistencias = remember(user) { obtenerAsistenciasMemoria(user) }

    // Cargar asistencias guardadas permanentemente en Room DB al iniciar
    LaunchedEffect(listaAsistencias) {
        val guardadas = repo.obtenerMapaAsistenciasGuardadas()
        listaAsistencias.forEach { curso ->
            curso.historialAlumnos.forEach { (sem, alumnos) ->
                alumnos.forEach { al ->
                    val clave = "${curso.codigo}|$sem|${al.nombreAlumno}"
                    guardadas[clave]?.let { estadoPersistido -> al.estado = estadoPersistido }
                }
            }
        }
    }

    var borradorAsistencias by remember { mutableStateOf(mapOf<String, String>()) }
    var mensajeGuardadoCurso by remember { mutableStateOf<String?>(null) }

    val esDocenteOAdmin = esProfesorAdmin(user) || esProfesorNormal(user)
    val subtituloRol = when {
        esAdminGeneral(user) -> "Vista Administrador General: Acceso total a todas las carreras, cursos y alumnos."
        esProfesorAdmin(user) -> "Vista Profesor Administrador (${user.carrera}): Acceso a todos los cursos y alumnos de tu carrera."
        esProfesorNormal(user) -> "Vista Docente: Gestiona únicamente los alumnos matriculados en tu curso asignado."
        else -> "Modo Estudiante: Consulta tus asistencias registradas en tus cursos matriculados."
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("Control de Asistencia Institucional", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0277BD))
            Text(subtituloRol, fontSize = 11.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(listaAsistencias) { item ->
            val estaExpandido = cursoExpandido == item.codigo || listaAsistencias.size == 1
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Carrera: ${item.carreraAsociada} | Docente: ${item.docenteAsignado}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text(text = item.curso, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                            Text(text = "Asistencia Global Promedio: ${item.porcentaje}", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold)
                        }
                        if (listaAsistencias.size > 1) {
                            IconButton(onClick = { cursoExpandido = if (estaExpandido) null else item.codigo }) {
                                Icon(if (estaExpandido) Icons.Default.KeyboardArrowUp else Icons.Default.Add, contentDescription = null, tint = Color(0xFF0277BD))
                            }
                        }
                    }
                    if (estaExpandido) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val semanas = listOf("Semana 1", "Semana 2", "Semana 3", "Semana 4", "Semana 5", "Semana 6")

                        if (!esDocenteOAdmin) {
                            // MODO ESTUDIANTE: Historial completo sin tocar semana por semana + selector Vertical / Horizontal
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Historial Completo del Ciclo:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF002B49)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { vistaHorizontalAsistencia = false },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (!vistaHorizontalAsistencia) Color(0xFF0277BD) else Color(0xFFE1F5FE),
                                            contentColor = if (!vistaHorizontalAsistencia) Color.White else Color(0xFF0277BD)
                                        ),
                                        modifier = Modifier.height(26.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("Vertical", fontSize = 10.sp, fontWeight = FontWeight.Bold) }

                                    Button(
                                        onClick = { vistaHorizontalAsistencia = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (vistaHorizontalAsistencia) Color(0xFF0277BD) else Color(0xFFE1F5FE),
                                            contentColor = if (vistaHorizontalAsistencia) Color.White else Color(0xFF0277BD)
                                        ),
                                        modifier = Modifier.height(26.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("Horizontal", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val registrosEstudiante = semanas.mapIndexed { idx, sem ->
                                val listaSem = item.historialAlumnos[sem] ?: mutableListOf()
                                val al = listaSem.firstOrNull {
                                    it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                                    user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                                    it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                                } ?: listaSem.firstOrNull()
                                Triple(sem, "08:00 - 10:30 • Aula A${201 + idx}", al?.estado ?: "Presente")
                            }

                            if (!vistaHorizontalAsistencia) {
                                // VISTA VERTICAL (Lista limpia estilo portal académico)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    registrosEstudiante.forEach { (sem, detalleAula, estadoEst) ->
                                        val esPresente = estadoEst == "Presente"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFFF8FAFC), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(sem, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF002B49))
                                                Text(detalleAula, fontSize = 10.sp, color = Color.Gray)
                                            }
                                            Surface(
                                                color = if (esPresente) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = estadoEst,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (esPresente) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // VISTA HORIZONTAL (Tarjetas deslizable horizontalmente por semana)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    registrosEstudiante.forEach { (sem, detalleAula, estadoEst) ->
                                        val esPresente = estadoEst == "Presente"
                                        Surface(
                                            color = Color(0xFFF8FAFC),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.width(120.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(sem, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF002B49))
                                                Text(detalleAula.substringAfter("• "), fontSize = 10.sp, color = Color.Gray)
                                                Surface(
                                                    color = if (esPresente) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = estadoEst,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (esPresente) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // MODO DOCENTE / ADMIN: Control semanal para tomar asistencia
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                semanas.forEach { sem ->
                                    val sel = semanaSeleccionada == sem
                                    Button(
                                        onClick = {
                                            semanaSeleccionada = sem
                                            mensajeGuardadoCurso = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (sel) Color(0xFF0277BD) else Color(0xFFE1F5FE), contentColor = if (sel) Color.White else Color(0xFF0277BD)),
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(sem, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            val listaAlumnos = item.historialAlumnos[semanaSeleccionada] ?: mutableListOf()
                            Text(
                                "Alumnos Matriculados en este Curso (${listaAlumnos.size}) - $semanaSeleccionada:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF002B49)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            var hayCambiosSinGuardar = false

                            listaAlumnos.forEach { alumnoReg ->
                                val claveBorrador = "${item.codigo}|$semanaSeleccionada|${alumnoReg.nombreAlumno}"
                                val estadoMostrado = borradorAsistencias[claveBorrador] ?: alumnoReg.estado
                                val estaModificado = borradorAsistencias.containsKey(claveBorrador) && borradorAsistencias[claveBorrador] != alumnoReg.estado
                                if (estaModificado) hayCambiosSinGuardar = true

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "• ${alumnoReg.nombreAlumno}", fontSize = 12.sp, color = Color.DarkGray)
                                        if (estaModificado) {
                                            Text("  * Pendiente de guardar en BD", fontSize = 9.sp, color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (estadoMostrado == "Presente") Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = estadoMostrado,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (estadoMostrado == "Presente") Color(0xFF2E7D32) else Color(0xFFD32F2F)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                mensajeGuardadoCurso = null
                                                val nuevoEstado = if (estadoMostrado == "Presente") "Ausente" else "Presente"
                                                val mapaActualizado = borradorAsistencias.toMutableMap()
                                                if (nuevoEstado == alumnoReg.estado) mapaActualizado.remove(claveBorrador)
                                                else mapaActualizado[claveBorrador] = nuevoEstado
                                                borradorAsistencias = mapaActualizado
                                            },
                                            modifier = Modifier.height(28.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD))
                                        ) {
                                            Text("Cambiar", fontSize = 9.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val mapaRestante = borradorAsistencias.toMutableMap()
                                        val aPersistir = mutableListOf<RegistroAsistenciaPersistenteEntity>()
                                        listaAlumnos.forEach { alumnoReg ->
                                            val clave = "${item.codigo}|$semanaSeleccionada|${alumnoReg.nombreAlumno}"
                                            val nuevoVal = mapaRestante.remove(clave)
                                            if (nuevoVal != null) alumnoReg.estado = nuevoVal
                                            aPersistir.add(
                                                RegistroAsistenciaPersistenteEntity(
                                                    clave = clave,
                                                    codigoCurso = item.codigo,
                                                    semana = semanaSeleccionada,
                                                    nombreAlumno = alumnoReg.nombreAlumno,
                                                    estado = alumnoReg.estado
                                                )
                                            )
                                        }
                                        borradorAsistencias = mapaRestante
                                        mensajeGuardadoCurso = "${item.codigo}_$semanaSeleccionada"
                                        scope.launch {
                                            repo.guardarAsistencias(aPersistir)
                                            NotificationHelper.enviarNotificacionPush(
                                                context,
                                                "Asistencia Guardada (${item.curso})",
                                                "Se actualizaron permanentemente las asistencias de $semanaSeleccionada."
                                            )
                                        }
                                    },
                                    enabled = hayCambiosSinGuardar,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32), disabledContainerColor = Color(0xFFBDBDBD)),
                                    modifier = Modifier.weight(1f).height(36.dp)
                                ) {
                                    Text(if (hayCambiosSinGuardar) "Guardar Cambios" else "Sin cambios pendientes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            if (mensajeGuardadoCurso == "${item.codigo}_$semanaSeleccionada") {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Guardado permanentemente en base de datos ($semanaSeleccionada).", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalificacionesView(user: UsuarioEntity) {
    val context = LocalContext.current
    val repo = remember { TecsupRepository(context) }
    val scope = rememberCoroutineScope()

    val calificacionesCursos = remember(user) { obtenerCalificacionesMemoria(user) }
    val cursosInfoMap = remember { obtenerTodosLosCursosInscritos().associateBy { it.codigo } }
        val esDocenteOAdmin = esProfesorAdmin(user) || esProfesorNormal(user) || esAdminGeneral(user)

    var tabCalif by remember { mutableStateOf(0) } // 0: Consolidado, 1: Detalle Curso, 2: Simulador
    var asistenciasGuardadasMap by remember { mutableStateOf(emptyMap<String, String>()) }
    var mensajeExcelSync by remember { mutableStateOf<String?>(null) }

    // Estados para Análisis de Rendimiento con Groq IA
    var analizandoConIA by remember { mutableStateOf(false) }
    var planEstudioIA by remember { mutableStateOf<String?>(null) }

    // Cargar notas y asistencias guardadas permanentemente en Room DB al abrir
    LaunchedEffect(calificacionesCursos) {
        val guardadas = repo.obtenerMapaNotasGuardadas()
        asistenciasGuardadasMap = repo.obtenerMapaAsistenciasGuardadas()
        calificacionesCursos.forEach { curso ->
            curso.alumnosCalificaciones.forEach { al ->
                val clave = "${curso.codigo}|${al.nombreAlumno}"
                guardadas[clave]?.let { saved ->
                    al.nota1 = saved.nota1
                    al.nota2 = saved.nota2
                    al.nota3 = saved.nota3
                    al.nota4 = saved.nota4
                    al.nota5 = saved.nota5
                }
            }
        }
    }

    var borradorNotas by remember { mutableStateOf(mapOf<String, List<String>>()) }
    var alumnoGuardadoMensaje by remember { mutableStateOf<String?>(null) }

    // Exportar Acta Excel (.csv con BOM UTF-8 para tildes)
    val exportExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                val sb = StringBuilder("\uFEFFCODIGO_CURSO;CURSO;ALUMNO;NOTA1;NOTA2;NOTA3;NOTA4;NOTA5;PROMEDIO\n")
                calificacionesCursos.forEach { curso ->
                    curso.alumnosCalificaciones.forEach { al ->
                        sb.append(
                            "${curso.codigo};${curso.curso};${al.nombreAlumno};" +
                            "${String.format(java.util.Locale.US, "%.1f", al.nota1)};" +
                            "${String.format(java.util.Locale.US, "%.1f", al.nota2)};" +
                            "${String.format(java.util.Locale.US, "%.1f", al.nota3)};" +
                            "${String.format(java.util.Locale.US, "%.1f", al.nota4)};" +
                            "${String.format(java.util.Locale.US, "%.1f", al.nota5)};" +
                            "${String.format(java.util.Locale.US, "%.2f", al.calcularPromedioFinal())}\n"
                        )
                    }
                }
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(sb.toString().toByteArray(Charsets.UTF_8))
                }
                mensajeExcelSync = "Acta exportada a Excel (.csv). Modifica las notas y vuelve a importarla."
            } catch (e: Exception) {
                mensajeExcelSync = "Error al exportar Excel: ${e.message}"
            }
        }
    }

    // Importar Notas modificadas desde Excel (.csv) y persistir en Room DB
    val importExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val lineas = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readLines().orEmpty()
                    var actualizados = 0
                    val nuevoBorrador = borradorNotas.toMutableMap()

                    lineas.drop(1).forEach { linea ->
                        val limpio = linea.replace("\uFEFF", "").trim()
                        if (limpio.isNotBlank()) {
                            val sep = if (limpio.contains(";")) ";" else ","
                            val cols = limpio.split(sep).map { it.trim() }
                            if (cols.size >= 8) {
                                val codCurso = cols[0]
                                val nomAlumno = cols[2]
                                val n1 = cols[3].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20.0)
                                val n2 = cols[4].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20.0)
                                val n3 = cols[5].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20.0)
                                val n4 = cols[6].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20.0)
                                val n5 = cols[7].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20.0)

                                if (n1 != null && n2 != null && n3 != null && n4 != null && n5 != null) {
                                    val cursoMatch = calificacionesCursos.firstOrNull { it.codigo.equals(codCurso, ignoreCase = true) }
                                    val alumnoMatch = cursoMatch?.alumnosCalificaciones?.firstOrNull {
                                        it.nombreAlumno.equals(nomAlumno, ignoreCase = true) ||
                                        it.nombreAlumno.contains(nomAlumno, ignoreCase = true) ||
                                        nomAlumno.contains(it.nombreAlumno, ignoreCase = true)
                                    }
                                    if (cursoMatch != null && alumnoMatch != null) {
                                        alumnoMatch.nota1 = n1
                                        alumnoMatch.nota2 = n2
                                        alumnoMatch.nota3 = n3
                                        alumnoMatch.nota4 = n4
                                        alumnoMatch.nota5 = n5
                                        val clave = "${cursoMatch.codigo}|${alumnoMatch.nombreAlumno}"
                                        nuevoBorrador.remove(clave)
                                        repo.guardarNotaAlumno(
                                            com.tecsup.tecsupplus.data.local.RegistroNotaPersistenteEntity(
                                                clave = clave,
                                                codigoCurso = cursoMatch.codigo,
                                                nombreAlumno = alumnoMatch.nombreAlumno,
                                                nota1 = n1,
                                                nota2 = n2,
                                                nota3 = n3,
                                                nota4 = n4,
                                                nota5 = n5
                                            )
                                        )
                                        actualizados++
                                    }
                                }
                            }
                        }
                    }
                    borradorNotas = nuevoBorrador
                    mensajeExcelSync = if (actualizados > 0) {
                        "Excel sincronizado: $actualizados registro(s) de notas actualizados en el sistema."
                    } else {
                        "No se encontraron coincidencias. Usa el formato exportado por el sistema."
                    }
                } catch (e: Exception) {
                    mensajeExcelSync = "Error al leer Excel: ${e.message}"
                }
            }
        }
    }

    // Cálculo preventivo de Riesgo Académico (< 13.0) y Riesgo de Inasistencias (>= 20% hacia límite 30% Tecsup)
    val alertasRiesgo = remember(calificacionesCursos, asistenciasGuardadasMap, user) {
        val listaAlertas = mutableListOf<String>()
        calificacionesCursos.forEach { curso ->
            val evaluarAlumnos = if (esDocenteOAdmin) {
                curso.alumnosCalificaciones.toList()
            } else {
                listOfNotNull(
                    curso.alumnosCalificaciones.firstOrNull {
                        it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                        user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                        it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                    } ?: curso.alumnosCalificaciones.firstOrNull()
                )
            }
            evaluarAlumnos.forEach { al ->
                val pf = al.calcularPromedioFinal()
                val registrosCurso = asistenciasGuardadasMap.filterKeys {
                    it.startsWith("${curso.codigo}|") && it.endsWith("|${al.nombreAlumno}")
                }
                val totalSesiones = maxOf(6, registrosCurso.size)
                val faltas = registrosCurso.values.count { it.equals("F", ignoreCase = true) || it.startsWith("Falta", ignoreCase = true) }
                val pctFaltas = (faltas * 100) / totalSesiones

                if (pf < 13.0 || pctFaltas >= 20) {
                    val motivo = buildList {
                        if (pf < 13.0) add("Promedio ${String.format("%.2f", pf)} (< 13.0)")
                        if (pctFaltas >= 20) add("Inasistencias $pctFaltas% (límite Tecsup 30% DI)")
                    }.joinToString(" y ")
                    val etiqueta = if (esDocenteOAdmin) "${al.nombreAlumno} (${curso.curso})" else curso.curso
                    listaAlertas.add("$etiqueta: $motivo")
                }
            }
        }
        listaAlertas
    }

    val subtituloNotas = when {
        esAdminGeneral(user) -> "Vista Administrador General: Visualiza, edita o importa desde Excel calificaciones de todas las carreras."
        esProfesorAdmin(user) -> "Vista Profesor Administrador (${user.carrera}): Visualiza e importa actas Excel de tu carrera."
        esProfesorNormal(user) -> "Vista Docente: Edita notas manualmente o sincroniza tu acta desde Excel (.csv)."
        else -> "Consulta tus calificaciones, alertas preventivas y análisis inteligente con IA."
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("Calificaciones y Consolidado Académico", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0277BD))
            Text(subtituloNotas, fontSize = 11.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))

            // Banner Rojo Preventivo (< 13.0 o >= 20% Inasistencias)
            if (alertasRiesgo.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (esDocenteOAdmin) "⚠️ ALERTA PREVENTIVA DE RIESGO ACADÉMICO (${alertasRiesgo.size})"
                            else "⚠️ ALERTA PREVENTIVA: RIESGO ACADÉMICO / ASISTENCIA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFB71C1C)
                        )
                        alertasRiesgo.take(4).forEach { alerta ->
                            Text("• $alerta", fontSize = 11.sp, color = Color(0xFFC62828))
                        }
                    }
                }
            }

            // Herramientas Excel para Docentes / Admin
            if (esDocenteOAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportExcelLauncher.launch("Acta_Notas_Tecsup_${user.username}.csv") },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Exportar Excel (.csv)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                    Button(
                        onClick = { importExcelLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*", "*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Subir Excel Modificado", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                if (mensajeExcelSync != null) {
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = mensajeExcelSync!!,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            } else {
                // Botón "Analizar mi rendimiento con IA" (Groq) para Estudiantes
                Button(
                    onClick = {
                        analizandoConIA = true
                        scope.launch {
                            val resumenNotas = buildString {
                                calificacionesCursos.forEach { curso ->
                                    val al = curso.alumnosCalificaciones.firstOrNull {
                                        it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                                        user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                                        it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                                    } ?: curso.alumnosCalificaciones.first()
                                    val creditos = 4
                                    appendLine(
                                        "- Curso: ${curso.curso} (${curso.codigo}) | Créditos: $creditos | " +
                                        "Notas: N1=${al.nota1}, N2=${al.nota2}, N3=${al.nota3}, N4=${al.nota4}, N5=${al.nota5} | " +
                                        "Promedio actual: ${String.format("%.2f", al.calcularPromedioFinal())}"
                                    )
                                }
                            }
                            val prompt = """
                                Analiza mis notas reales del ciclo actual en Tecsup Arequipa (nota mínima aprobatoria: 13.0) y ármame un plan de estudio concreto y accionable, priorizando los cursos con mayor peso en créditos donde estoy más ajustado o debajo de 13.0.
                                Mis calificaciones actuales son:
                                $resumenNotas
                            """.trimIndent()
                            val res = repo.consultarAsistenteIA(prompt, user.rol, user.carrera, resumenNotas)
                            planEstudioIA = res.getOrElse { "No se pudo conectar con Groq IA: ${it.message}" }
                            analizandoConIA = false
                        }
                    },
                    enabled = !analizandoConIA,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF002B49)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).height(40.dp)
                ) {
                    Text(
                        text = if (analizandoConIA) "Analizando rendimiento con Groq IA..." else "✨ Analizar mi rendimiento con IA",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                }

                if (planEstudioIA != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Plan de Estudio Personalizado (Groq IA)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0277BD))
                                TextButton(onClick = { planEstudioIA = null }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Cerrar", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            Text(planEstudioIA!!, fontSize = 11.sp, color = Color(0xFF102027), lineHeight = 15.sp)
                        }
                    }
                }
            }

            // 3 Secciones para Estudiante: Consolidado | Detalle Curso | Simulador (Semanas 7-16)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tabsCal = if (!esDocenteOAdmin) listOf("Consolidado", "Detalle Curso", "Simulador") else listOf("Detalle Curso", "Acta Consolidada")
                tabsCal.forEachIndexed { idx, tituloTab ->
                    val activo = tabCalif == idx
                    Button(
                        onClick = { tabCalif = idx },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activo) Color(0xFF0277BD) else Color(0xFFE1F5FE),
                            contentColor = if (activo) Color.White else Color(0xFF0277BD)
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Text(tituloTab, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if ((!esDocenteOAdmin && (tabCalif == 0 || tabCalif == 2)) || (esDocenteOAdmin && tabCalif == 1)) {
            if (!esDocenteOAdmin) {
                // CONSOLIDADO INTERACTIVO + SIMULADOR DE NOTAS (MVVM + UDF)
                item {
                    val consolidadoVm: ConsolidadoViewModel = viewModel()
                    val simState by consolidadoVm.uiState.collectAsState()

                    val listaCursosSim = remember(calificacionesCursos, user, notasGuardadas.toMap()) {
                        calificacionesCursos.map { curso ->
                            val al = curso.alumnosCalificaciones.firstOrNull {
                                it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                                user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                                it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                            } ?: curso.alumnosCalificaciones.first()
                            CursoResumenSimulacion(
                                nombre = curso.curso,
                                creditos = 4,
                                nota1 = notasGuardadas["${curso.codigo}|${al.nombreAlumno}"]?.nota1 ?: al.nota1,
                                nota2 = notasGuardadas["${curso.codigo}|${al.nombreAlumno}"]?.nota2 ?: al.nota2,
                                nota3 = notasGuardadas["${curso.codigo}|${al.nombreAlumno}"]?.nota3 ?: al.nota3,
                                nota4 = notasGuardadas["${curso.codigo}|${al.nombreAlumno}"]?.nota4 ?: al.nota4,
                                nota5Actual = notasGuardadas["${curso.codigo}|${al.nombreAlumno}"]?.nota5 ?: al.nota5
                            )
                        }
                    }

                    LaunchedEffect(listaCursosSim) {
                        consolidadoVm.cargarCursosParaSimulacion(listaCursosSim)
                    }

                    val (promedioPonderadoSim, creditosAprobadosSim) = remember(simState.cursos, simState.notasSimuladasMap) {
                        consolidadoVm.calcularPromedioPonderadoSimulado()
                    }
                    val totalCreditos = simState.cursos.sumOf { it.creditos }

                    SimuladorNotasCard(
                        cursos = simState.cursos,
                        notasSimuladasMap = simState.notasSimuladasMap,
                        promedioPonderado = promedioPonderadoSim,
                        creditosAprobados = creditosAprobadosSim,
                        totalCreditos = totalCreditos,
                        onNotaSimuladaChange = { cursoNom, nuevaN5 ->
                            consolidadoVm.actualizarNotaSimulada(cursoNom, nuevaN5)
                        },
                        onResetSimulacion = { consolidadoVm.reiniciarSimulacion() },
                        onSimular13Click = { consolidadoVm.simularConformismo13() },
                        onExportarPdfClick = { consolidadoVm.generarYCompartirPdf(context, user) },
                        onExportarCsvClick = { consolidadoVm.generarYCompartirCsv(context, user) },
                        esBecadoInicial = user.username.contains("becado", ignoreCase = true) || user.nombreCompleto.contains("Beca", ignoreCase = true),
                        modoVista = if (tabCalif == 0) 1 else 2
                    )
                }
            } else {
                // CONSOLIDADO ACTA RESUMEN PARA DOCENTES Y ADMINS
                items(calificacionesCursos) { curso ->
                    val promedios = curso.alumnosCalificaciones.map { it.calcularPromedioFinal() }
                    val promAula = if (promedios.isNotEmpty()) promedios.average() else 0.0
                    val aprobados = promedios.count { it >= 13.0 }
                    val pctAprobados = if (promedios.isNotEmpty()) (aprobados * 100) / promedios.size else 0

                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Acta Consolidada: ${curso.curso}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                            Text("Carrera: ${curso.carreraAsociada} | Docente: ${curso.docenteAsignado}", fontSize = 11.sp, color = Color.Gray)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Promedio Aula: ${String.format("%.2f", promAula)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF002B49))
                                Text("Aprobados: $aprobados/${promedios.size} ($pctAprobados%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                            Divider()
                            curso.alumnosCalificaciones.forEach { al ->
                                val pf = al.calcularPromedioFinal()
                                val aprobado = pf >= 13.0
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("• ${al.nombreAlumno}", fontSize = 12.sp, color = Color.DarkGray, modifier = Modifier.weight(1f))
                                    Text(
                                        text = "${String.format("%.2f", pf)} (${if (aprobado) "Aprobado" else "Desaprobado"})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (aprobado) Color(0xFF2E7D32) else Color(0xFFC62828)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // VISTA DETALLE POR SEMANA (CON GUARDADO PERSISTENTE EN ROOM DB + PUSH)
            items(calificacionesCursos) { item ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "${item.curso} (${item.carreraAsociada})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                        Text(text = "Docente: ${item.docenteAsignado}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                        Text(text = "Fórmula: ${item.formula}", fontSize = 10.sp, color = Color.DarkGray)
                        Spacer(modifier = Modifier.height(10.dp))

                        val alumnosAMostrar = if (!esDocenteOAdmin) {
                            item.alumnosCalificaciones.filter {
                                it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                                user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                                it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                            }.ifEmpty { listOf(item.alumnosCalificaciones.first()) }
                        } else {
                            item.alumnosCalificaciones
                        }

                        alumnosAMostrar.forEach { alumno ->
                            val claveAlumno = "${item.codigo}|${alumno.nombreAlumno}"
                            val notasOficiales = listOf(alumno.nota1, alumno.nota2, alumno.nota3, alumno.nota4, alumno.nota5)
                            val textosBorrador = borradorNotas[claveAlumno] ?: notasOficiales.map { it.toString() }

                            val notasPreview = textosBorrador.mapIndexed { idx, txt ->
                                val parsed = txt.toDoubleOrNull()
                                if (parsed != null && parsed in 0.0..20.0) parsed else notasOficiales[idx]
                            }
                            val promedioPreview = notasPreview[0] * 0.30 + notasPreview[1] * 0.20 + notasPreview[2] * 0.20 + notasPreview[3] * 0.20 + notasPreview[4] * 0.10
                            val hayCambiosNotas = borradorNotas.containsKey(claveAlumno) && notasPreview != notasOficiales

                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = if (esDocenteOAdmin) alumno.nombreAlumno else "${user.nombreCompleto} (Tú)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF002B49))
                                            if (hayCambiosNotas) {
                                                Text("Notas editadas sin guardar en BD", fontSize = 9.sp, color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Surface(color = Color(0xFFE8F5E9), shape = RoundedCornerShape(4.dp)) {
                                            Text(
                                                text = "Promedio: ${String.format("%.2f", if (hayCambiosNotas) promedioPreview else alumno.calcularPromedioFinal())}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    val etiquetas = listOf("S1 (Teoría)", "S2 (Lab 1)", "S3 (Parcial)", "S4 (Lab 2)", "S5 (Examen)")

                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        etiquetas.forEachIndexed { idx, etiqueta ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(etiqueta, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                                                Spacer(modifier = Modifier.height(2.dp))
                                                if (esDocenteOAdmin) {
                                                    OutlinedTextField(
                                                        value = textosBorrador[idx],
                                                        onValueChange = { nuevoValor ->
                                                            alumnoGuardadoMensaje = null
                                                            val listaMutable = textosBorrador.toMutableList()
                                                            listaMutable[idx] = nuevoValor
                                                            val mapaActualizado = borradorNotas.toMutableMap()
                                                            mapaActualizado[claveAlumno] = listaMutable
                                                            borradorNotas = mapaActualizado
                                                        },
                                                        modifier = Modifier.width(65.dp).height(50.dp),
                                                        singleLine = true,
                                                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                    )
                                                } else {
                                                    Surface(color = Color(0xFFE1F5FE), shape = RoundedCornerShape(4.dp)) {
                                                        Text(
                                                            text = "${notasOficiales[idx]}",
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF0277BD),
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (esDocenteOAdmin) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    alumno.nota1 = notasPreview[0]
                                                    alumno.nota2 = notasPreview[1]
                                                    alumno.nota3 = notasPreview[2]
                                                    alumno.nota4 = notasPreview[3]
                                                    alumno.nota5 = notasPreview[4]
                                                    val mapaActualizado = borradorNotas.toMutableMap()
                                                    mapaActualizado.remove(claveAlumno)
                                                    borradorNotas = mapaActualizado
                                                    alumnoGuardadoMensaje = claveAlumno

                                                    scope.launch {
                                                        repo.guardarNotaAlumno(
                                                            RegistroNotaPersistenteEntity(
                                                                clave = claveAlumno,
                                                                codigoCurso = item.codigo,
                                                                nombreAlumno = alumno.nombreAlumno,
                                                                nota1 = alumno.nota1,
                                                                nota2 = alumno.nota2,
                                                                nota3 = alumno.nota3,
                                                                nota4 = alumno.nota4,
                                                                nota5 = alumno.nota5
                                                            )
                                                        )
                                                        NotificationHelper.enviarNotificacionPush(
                                                            context,
                                                            "Calificaciones Actualizadas (${item.curso})",
                                                            "Se guardaron permanentemente las notas de ${alumno.nombreAlumno} (Promedio: ${String.format("%.2f", alumno.calcularPromedioFinal())})."
                                                        )
                                                    }
                                                },
                                                enabled = hayCambiosNotas,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF2E7D32),
                                                    disabledContainerColor = Color(0xFFBDBDBD)
                                                ),
                                                modifier = Modifier.weight(1f).height(34.dp)
                                            ) {
                                                Text(
                                                    text = if (hayCambiosNotas) "Guardar Notas" else "Notas al día",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }

                                            if (hayCambiosNotas) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val mapaActualizado = borradorNotas.toMutableMap()
                                                        mapaActualizado.remove(claveAlumno)
                                                        borradorNotas = mapaActualizado
                                                    },
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Text("Descartar", fontSize = 11.sp, color = Color(0xFFC62828))
                                                }
                                            }
                                        }

                                        if (alumnoGuardadoMensaje == claveAlumno) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Notas de ${alumno.nombreAlumno} guardadas en Room DB.",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HorarioClasesView(user: UsuarioEntity) {
    var esVistaGeneral by remember { mutableStateOf(true) }
    val versionHorarios = horariosPersonalizadosAdmin.size + horariosPersonalizadosAdmin.values.hashCode()
    val cursosDelUser = remember(user, versionHorarios) { obtenerCursosParaUsuario(user) }
    val puedeEditarHorario = esAdminGeneral(user) || esProfesorAdmin(user)

    var cursoEditandoHorario by remember { mutableStateOf<CursoInscritoModel?>(null) }
    var editDia by remember { mutableStateOf("Lunes") }
    var editHora by remember { mutableStateOf("") }
    var editAula by remember { mutableStateOf("") }
    val diasSemana = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")

    if (cursoEditandoHorario != null) {
        val cEdit = cursoEditandoHorario!!
        AlertDialog(
            onDismissRequest = { cursoEditandoHorario = null },
            title = {
                Text("Modificar Horario Oficial", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF002B49))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${cEdit.nombre} (${cEdit.codigo})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFF0277BD))
                    Text("Selecciona el día:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        diasSemana.forEach { d ->
                            FilterChip(
                                selected = editDia.equals(d, ignoreCase = true),
                                onClick = { editDia = d },
                                label = { Text(d.take(3), fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editHora,
                        onValueChange = { editHora = it },
                        label = { Text("Hora de clase (ej. 08:00 am)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAula,
                        onValueChange = { editAula = it },
                        label = { Text("Aula / Laboratorio (ej. Aula A405)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        horariosPersonalizadosAdmin[cEdit.codigo] = HorarioOverride(
                            diaClase = editDia,
                            horaClase = editHora.ifBlank { cEdit.horaClase },
                            aulaDocente = editAula.ifBlank { cEdit.aulaDocente }
                        )
                        cursoEditandoHorario = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD))
                ) {
                    Text("Guardar Cambios", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cursoEditandoHorario = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("HORARIO DE CLASES - 2026-2", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0277BD))
                Text(
                    text = if (puedeEditarHorario) "Modo Gestión Admin • Toca un curso para editar"
                    else if (esVistaGeneral) "Modo: Matriz General Semanal" else "Modo: Detalle por Día",
                    fontSize = 11.sp,
                    color = if (puedeEditarHorario) Color(0xFF2E7D32) else Color.Gray,
                    fontWeight = if (puedeEditarHorario) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            Button(onClick = { esVistaGeneral = !esVistaGeneral }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD)), modifier = Modifier.height(36.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (esVistaGeneral) "Por Día" else "General", fontSize = 11.sp, color = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (esVistaGeneral) {
            val horizontalScrollState = rememberScrollState()
            val verticalScrollState = rememberScrollState()
            Card(modifier = Modifier.fillMaxSize(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(12.dp).verticalScroll(verticalScrollState).horizontalScroll(horizontalScrollState)) {
                    Row(modifier = Modifier.background(Color(0xFF0277BD)).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.width(70.dp), contentAlignment = Alignment.Center) { Text("Hora", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        diasSemana.forEach { dia ->
                            Box(modifier = Modifier.width(110.dp), contentAlignment = Alignment.Center) { Text(dia, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    cursosDelUser.forEach { curso ->
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.width(70.dp).background(Color(0xFFF0F7FF)).padding(4.dp), contentAlignment = Alignment.Center) { Text(curso.horaClase, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD)) }
                            diasSemana.forEach { dia ->
                                val esDiaClase = curso.diaClase.equals(dia, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        if (esDiaClase && puedeEditarHorario) {
                                            cursoEditandoHorario = curso
                                            editDia = curso.diaClase
                                            editHora = curso.horaClase
                                            editAula = curso.aulaDocente
                                        }
                                    },
                                    enabled = esDiaClase && puedeEditarHorario,
                                    color = if (esDiaClase) Color(0xFFE1F5FE) else Color(0xFFFAFAFA),
                                    shape = RoundedCornerShape(4.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.LightGray),
                                    modifier = Modifier.width(110.dp).height(58.dp)
                                ) {
                                    Box(modifier = Modifier.padding(4.dp), contentAlignment = Alignment.Center) {
                                        if (esDiaClase) {
                                            val sufijoEdit = if (puedeEditarHorario) " ✏️" else ""
                                            Text("${curso.codigo}$sufijoEdit\n${curso.aulaDocente}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1), textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var diaSeleccionado by remember { mutableStateOf("Lunes") }
            val scrollDiasState = rememberScrollState()
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollDiasState), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                diasSemana.forEach { dia ->
                    val seleccionado = dia == diaSeleccionado
                    Button(onClick = { diaSeleccionado = dia }, colors = ButtonDefaults.buttonColors(containerColor = if (seleccionado) Color(0xFF0277BD) else Color.White, contentColor = if (seleccionado) Color.White else Color(0xFF0277BD)), modifier = Modifier.height(38.dp)) {
                        Text(dia, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val clasesFiltradasDia = cursosDelUser.filter { it.diaClase.equals(diaSeleccionado, ignoreCase = true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                if (clasesFiltradasDia.isEmpty()) {
                    item {
                        Text("No hay clases programadas para el día $diaSeleccionado.", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    items(clasesFiltradasDia) { curso ->
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color(0xFFE1F5FE), shape = RoundedCornerShape(4.dp)) {
                                        Text(curso.horaClase, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                                    }
                                    if (puedeEditarHorario) {
                                        OutlinedButton(
                                            onClick = {
                                                cursoEditandoHorario = curso
                                                editDia = curso.diaClase
                                                editHora = curso.horaClase
                                                editAula = curso.aulaDocente
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(30.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color(0xFF0277BD))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Editar Horario", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("${curso.nombre} (${curso.seccion})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF002B49))
                                Text("Ubicación: ${curso.aulaDocente} | Docente: ${curso.docenteAsignado}", fontSize = 12.sp, color = Color.DarkGray)
                                Spacer(modifier = Modifier.height(8.dp))
                                val ctxCal = LocalContext.current
                                OutlinedButton(
                                    onClick = {
                                        val intentCal = android.content.Intent(android.content.Intent.ACTION_INSERT).apply {
                                            data = android.provider.CalendarContract.Events.CONTENT_URI
                                            putExtra(android.provider.CalendarContract.Events.TITLE, "Clase Tecsup: ${curso.nombre}")
                                            putExtra(android.provider.CalendarContract.Events.EVENT_LOCATION, "Tecsup Arequipa - ${curso.aulaDocente}")
                                            putExtra(android.provider.CalendarContract.Events.DESCRIPTION, "Docente: ${curso.docenteAsignado} | Horario: ${curso.diaClase} ${curso.horaClase}")
                                        }
                                        ctxCal.startActivity(intentCal)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF0277BD))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Agregar a Google Calendar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapaCampusArequipaView(user: UsuarioEntity) {
    CampusMapScreen(user)
}

@Composable
fun SituacionActualView(user: UsuarioEntity, onIrACalificaciones: () -> Unit = {}) {
    val cursos = remember(user) { obtenerCursosParaUsuario(user) }
    val calificaciones = remember(user) { obtenerCalificacionesMemoria(user) }
    val esEstudiante = !esAdminGeneral(user) && !esProfesorAdmin(user) && !esProfesorNormal(user)
    val ctxPen = LocalContext.current
    val repoSituacion = remember { TecsupRepository(ctxPen) }
    val asistenciasMem = remember(user) { obtenerAsistenciasMemoria(user) }
    val mapaAsisRoom = remember { mutableStateMapOf<String, String>() }
    val mapaNotasRoom = remember { mutableStateMapOf<String, RegistroNotaPersistenteEntity>() }
    LaunchedEffect(user) {
        mapaAsisRoom.clear(); mapaAsisRoom.putAll(repoSituacion.obtenerMapaAsistenciasGuardadas())
        mapaNotasRoom.clear(); mapaNotasRoom.putAll(repoSituacion.obtenerMapaNotasGuardadas())
    }
    val prefsPen = remember { ctxPen.getSharedPreferences("tecsup_pensiones_prefs", android.content.Context.MODE_PRIVATE) }
    val todosAlumnosAdmin = remember { obtenerCursosParaUsuario(user).flatMap { obtenerAlumnosPorCurso(it.codigo, it.carreraAsociada) }.distinct().sorted() }
    val deudoresDefault = remember { setOf("Mateo Alejandro Quispe", "Camila Torres", "Brayan Mamani") }
    val conceptosCuotas = remember { listOf("Cuota 1 (Agosto)", "Cuota 2 (Septiembre)", "Cuota 3 (Octubre)", "Cuota 4 (Noviembre - Actual)") }
    val mapaCuotas = remember { mutableStateMapOf<String, Boolean>().apply { todosAlumnosAdmin.forEach { al -> for (idx in 0..3) { val defOk = if (idx < 3) true else !deudoresDefault.contains(al); put("$al|$idx", prefsPen.getBoolean("$al|$idx", defOk)) } } } }
    var alumnoExpandido by remember { mutableStateOf<String?>(null) }
    var hayCambiosPen by remember { mutableStateOf(false) }
    val riesgosFaltas = remember(user.nombreCompleto, asistenciasMem, mapaAsisRoom.size) {
        asistenciasMem.mapNotNull { cur ->
            val totalSems = cur.historialAlumnos.size.coerceAtLeast(6)
            val faltas = cur.historialAlumnos.count { (sem, listaAl) ->
                val al = listaAl.firstOrNull { it.nombreAlumno.equals(user.nombreCompleto, true) || user.nombreCompleto.contains(it.nombreAlumno, true) }
                val est = mapaAsisRoom["${cur.codigo}|$sem|${al?.nombreAlumno ?: user.nombreCompleto}"] ?: al?.estado ?: ""
                est.equals("F", true) || est.startsWith("Ausente", true) || est.startsWith("Falta", true)
            }
            val pctCiclo = (faltas * 100) / 16
            if (faltas >= 2) "Inasistencias en ${cur.curso}: $faltas de 16 sesiones ($pctCiclo% de 16 sem. - límite DPI 30%)" else null
        }
    }
    val riesgosNotas = remember(user.nombreCompleto, calificaciones, mapaNotasRoom.size) {
        calificaciones.mapNotNull { c ->
            val al = c.alumnosCalificaciones.firstOrNull { it.nombreAlumno.equals(user.nombreCompleto, true) || user.nombreCompleto.contains(it.nombreAlumno, true) } ?: return@mapNotNull null
            val g = mapaNotasRoom["${c.codigo}|${al.nombreAlumno}"]
            val pr = if (g != null) (g.nota1 * 0.30 + g.nota2 * 0.20 + g.nota3 * 0.20 + g.nota4 * 0.20 + g.nota5 * 0.10) else al.calcularPromedioFinal()
            if (pr < 13.0) "Promedio desaprobatorio en ${c.curso}: ${String.format("%.2f", pr)} / 20 (mínimo 13.0)" else null
        }
    }
    val esBecadoActual = user.username.contains("becado", true) || user.nombreCompleto.contains("Beca", true)
    val riesgoPension = remember(user.nombreCompleto, mapaCuotas.toMap(), esBecadoActual) {
        if (esBecadoActual) emptyList() else {
            val pendientes = (0..3).filter { idx -> mapaCuotas["${user.nombreCompleto}|$idx"] != true }.map { conceptosCuotas[it] }
            if (pendientes.isNotEmpty()) listOf("Pensión pendiente: ${pendientes.joinToString(", ")} (S/ ${pendientes.size * 850}.00)") else emptyList()
        }
    }
    val listaRiesgosActual = riesgosFaltas + riesgosNotas + riesgoPension

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Usuario: ${user.nombreCompleto}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Rol: ${user.rol} | Carrera: ${user.carrera ?: "General"}", fontSize = 13.sp, color = Color.DarkGray)
                    Text(text = "Sede: Arequipa | Estado: ACTIVO (Semana 6 de 16)", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                }
            }
        }

        // ALERTA PREVENTIVA DE INASISTENCIAS (REGLA DPI 30% TECSUP)
        if (esEstudiante) {
            item {
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("⚠️", fontSize = 20.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ALERTA PREVENTIVA DE RIESGO ACADÉMICO (${listaRiesgosActual.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFE65100)
                            )
                            Text(
                                text = listaRiesgosActual.joinToString("\n") { "• $it" },
                                fontSize = 11.sp,
                                color = Color(0xFF4E342E)
                            )
                        }
                    }
                }
            }
        }

        if (esAdminGeneral(user)) { item { Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(1.dp)) { Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { val pendientesCount = todosAlumnosAdmin.count { al -> (0..3).any { idx -> mapaCuotas["$al|$idx"] != true } }; Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column { Text("Control de Pensiones (Ciclo 2026-II)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A)); Text("Historial Sem 1 a Sem 6 · S/ 850.00 c/u", fontSize = 11.sp, color = Color(0xFF0277BD), fontWeight = FontWeight.SemiBold) }; Surface(color = if (pendientesCount > 0) Color(0xFFFFFBEB) else Color(0xFFDCFCE7), border = androidx.compose.foundation.BorderStroke(1.dp, if (pendientesCount > 0) Color(0xFFFDE68A) else Color(0xFFBBF7D0)), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) { Text(if (pendientesCount > 0) "$pendientesCount con deuda" else "Todos al día", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (pendientesCount > 0) Color(0xFFB45309) else Color(0xFF166534)) } }; Text("Toca un alumno para ver y editar sus 4 cuotas del ciclo:", fontSize = 10.sp, color = Color(0xFF64748B)); todosAlumnosAdmin.forEach { alumno -> val pagadasAl = (0..3).count { idx -> mapaCuotas["$alumno|$idx"] == true }; val alDia = pagadasAl == 4; val abierto = alumnoExpandido == alumno; Column(modifier = Modifier.fillMaxWidth().background(Color(0xFFF8FAFC), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text(alumno, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155)); Text("$pagadasAl/4 cuotas pagadas ${if (abierto) "▲" else "▼"}", fontSize = 10.sp, color = Color(0xFF64748B)) }; Surface(onClick = { alumnoExpandido = if (abierto) null else alumno }, color = if (alDia) Color(0xFFDCFCE7) else Color(0xFFFEE2E2), shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)) { Text(text = if (alDia) "AL DÍA (4/4)" else "PENDIENTE (${4 - pagadasAl})", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (alDia) Color(0xFF166534) else Color(0xFF991B1B)) } }; if (abierto) { conceptosCuotas.forEachIndexed { idx, titulo -> val cOk = mapaCuotas["$alumno|$idx"] == true; Row(modifier = Modifier.fillMaxWidth().background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("$titulo · S/ 850.00", fontSize = 11.sp, color = Color(0xFF334155)); Surface(onClick = { mapaCuotas["$alumno|$idx"] = !cOk; hayCambiosPen = true }, color = if (cOk) Color(0xFFDCFCE7) else Color(0xFFFEE2E2), shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)) { Text(text = if (cOk) "PAGADO" else "PENDIENTE", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (cOk) Color(0xFF166534) else Color(0xFF991B1B)) } } } } } }; Button(onClick = { val ed = prefsPen.edit(); mapaCuotas.forEach { (k, v) -> ed.putBoolean(k, v) }; ed.apply(); hayCambiosPen = false; android.widget.Toast.makeText(ctxPen, "Pensiones guardadas y sincronizadas con IA", android.widget.Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (hayCambiosPen) Color(0xFF003B73) else Color(0xFF0277BD)), shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) { Text(if (hayCambiosPen) "Guardar cambios pendientes" else "Guardar estado de pensiones", fontWeight = FontWeight.Bold, fontSize = 12.sp) } } } } }; // 1. NOTAS ACTUALES ARRIBA (Lo primero que quiere ver el estudiante)
        if (esEstudiante) {
            item {
                val resumenNotas = calificaciones.map { c ->
                    val al = c.alumnosCalificaciones.firstOrNull {
                        it.nombreAlumno.equals(user.nombreCompleto, ignoreCase = true) ||
                        user.nombreCompleto.contains(it.nombreAlumno, ignoreCase = true) ||
                        it.nombreAlumno.contains(user.nombreCompleto, ignoreCase = true)
                    } ?: c.alumnosCalificaciones.first()
                    val g = mapaNotasRoom["${c.codigo}|${al.nombreAlumno}"]
                    val promReal = if (g != null) (g.nota1 * 0.30 + g.nota2 * 0.20 + g.nota3 * 0.20 + g.nota4 * 0.20 + g.nota5 * 0.10) else al.calcularPromedioFinal()
                    c.curso to promReal
                }
                val promedioGeneral = if (resumenNotas.isNotEmpty()) resumenNotas.map { it.second }.average() else 0.0

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF002B49)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("MIS NOTAS ACTUALES DEL CICLO", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFFFD54F))
                                Text("Promedio Ponderado: ${String.format("%.2f", promedioGeneral)}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF81C784))
                            }
                            Button(
                                onClick = onIrACalificaciones,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Ver Notas →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        resumenNotas.forEach { (nombreCurso, prom) ->
                            val aprobado = prom >= 13.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(nombreCurso, fontSize = 11.sp, color = Color.White, modifier = Modifier.weight(1f))
                                Surface(
                                    color = if (aprobado) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = String.format("%.2f", prom),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. ESTADO DE PENSIONES ABAJO DE NOTAS
            item {
                val consolidadoVm: ConsolidadoViewModel = viewModel()
                val simState by consolidadoVm.uiState.collectAsState()
                GuiaPensionesCard(
                    codigoAlumno = "TEC-${user.id.toString().padStart(4, '0')}-${user.username.uppercase().take(4)}",
                    cuotas = remember(user.nombreCompleto, simState.cuotasPension) { val defOkEst = !deudoresDefault.contains(user.nombreCompleto); simState.cuotasPension.mapIndexed { idx, c -> val ok = prefsPen.getBoolean("${user.nombreCompleto}|$idx", if (idx < 3) true else defOkEst); c.copy(pagada = ok) } }
                )
            }
        }

        // 3. RESUMEN DE CURSOS Y ACCESOS AL FINAL
        item { Text(if (esProfesorNormal(user)) "Mi Curso Asignado" else "Resumen de Cursos y Accesos", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0277BD)) }
        items(cursos) { item ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(item.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Docente: ${item.docenteAsignado} | ${item.detalle}", fontSize = 12.sp, color = Color.DarkGray)
                }
            }
        }
    }
}
@Composable
fun InscripcionCursosView(user: UsuarioEntity) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tecsup_links_grupos", android.content.Context.MODE_PRIVATE) }
    val cursosInscritos = remember(user) { obtenerCursosParaUsuario(user) }
    val puedeEditarLink = esAdminGeneral(user) || esProfesorAdmin(user) || esProfesorNormal(user)

    var cursoEditando by remember { mutableStateOf<CursoInscritoModel?>(null) }
    var textoNuevoLink by remember { mutableStateOf("") }
    var versionLinks by remember { mutableIntStateOf(0) }

    if (cursoEditando != null) {
        AlertDialog(
            onDismissRequest = { cursoEditando = null },
            title = { Text("Editar Enlace del Grupo", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Curso: ${cursoEditando!!.nombre}", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = textoNuevoLink,
                        onValueChange = { textoNuevoLink = it },
                        label = { Text("URL de WhatsApp / Teams", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limpio = textoNuevoLink.trim()
                        if (limpio.isNotEmpty()) {
                            prefs.edit().putString("link_${cursoEditando!!.codigo}", limpio).apply()
                            versionLinks++
                            android.widget.Toast.makeText(context, "Enlace actualizado", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        cursoEditando = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD))
                ) { Text("Guardar Enlace", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { cursoEditando = null }) { Text("Cancelar") }
            }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text(
                text = if (puedeEditarLink) "Gestión de Grupos y Enlaces Oficiales" else "Cursos y Enlaces a Grupos de WhatsApp",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color(0xFF0277BD)
            )
            Text(
                text = if (puedeEditarLink) "Puedes abrir o editar el enlace oficial de comunicación para tus alumnos." else "Haz clic en 'Grupo' para unirte al chat oficial del curso.",
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        items(cursosInscritos, key = { "${it.codigo}_$versionLinks" }) { item ->
            val enlaceActual = prefs.getString("link_${item.codigo}", item.wppGroup) ?: item.wppGroup
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(item.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0277BD), modifier = Modifier.weight(1f))
                        Surface(color = Color(0xFFE1F5FE), shape = RoundedCornerShape(6.dp)) {
                            Text(item.seccion, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Código: ${item.codigo} | Docente: ${item.docenteAsignado}", fontSize = 12.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = Color(0xFFF0FDF4),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text("Canal de Comunicación", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF14532D))
                                Text(enlaceActual, fontSize = 10.sp, color = Color(0xFF166534), maxLines = 1)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (puedeEditarLink) {
                                    OutlinedButton(
                                        onClick = {
                                            cursoEditando = item
                                            textoNuevoLink = enlaceActual
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Editar Link", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                                    }
                                }
                                Button(
                                    onClick = {
                                        try {
                                            val urlFinal = if (enlaceActual.startsWith("http")) enlaceActual else "https://$enlaceActual"
                                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urlFinal))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, "No se pudo abrir el enlace", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Grupo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun EncuestasView() {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Encuestas Institucionales", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0277BD))
        Spacer(modifier = Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Evaluación Docente Ciclo 2026-2", fontWeight = FontWeight.Bold)
                Text("Estado: Pendiente por realizar", fontSize = 12.sp, color = Color.Red)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD))) { Text("Completar Encuesta", color = Color.White) }
            }
        }
    }
}

@Composable
fun AsistenteIAView(user: UsuarioEntity) {
    val context = LocalContext.current
    val repo = remember { TecsupRepository(context) }
    val scope = rememberCoroutineScope()

    // Solicitar permiso de notificaciones Push en Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        NotificationHelper.crearCanal(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Estado real de conexión Online / Offline
    val estaOnline = remember {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(net)
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    var promptTexto by remember { mutableStateOf("") }
    var cargandoIA by remember { mutableStateOf(false) }
    var abrirNearpodInline by remember { mutableStateOf(false) }

    val historialChat = remember {
        mutableStateListOf(
            "IA TecsupPlus (Groq Llama 3.1)" to "¡Hola ${user.nombreCompleto}! Soy tu asistente académico conectado a Groq IA. Puedes escribirme o usar el botón de micrófono para dictarme por voz."
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Control por Voz (Speech-to-Text nativo de Android)
    val vozLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val textoDictado = matches?.firstOrNull()
            if (!textoDictado.isNullOrBlank()) {
                promptTexto = textoDictado
            }
        }
    }

    if (abrirNearpodInline) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedButton(
                onClick = { abrirNearpodInline = false },
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            ) {
                Text("Volver al Asistente IA por Voz", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            AprendizajeCognitivoView(user)
        }
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Asistente Académico IA + Voz", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0277BD))
                    Text("Impulsado por Groq (Llama 3.1 8B Instant)", fontSize = 11.sp, color = Color.Gray)
                }
                Surface(
                    color = if (estaOnline) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (estaOnline) "● Online" else "● Modo Offline",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (estaOnline) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Accesos rápidos a Aprendizaje Cognitivo y Notificación Push de prueba
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { abrirNearpodInline = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text("Aprendizaje Cognitivo", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = {
                        NotificationHelper.enviarNotificacionPush(
                            context,
                            "Recordatorio TecsupPlus",
                            "Tu siguiente clase comienza en 15 minutos. ¡Revisa tu aula en el Plano del Campus!"
                        )
                    },
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text("Probar Push", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                }
            }
        }

        items(historialChat.size) { index ->
            val (emisor, mensaje) = historialChat[index]
            val esUsuario = emisor == "Tú"
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (esUsuario) Color(0xFFE1F5FE) else Color.White)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(emisor, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (esUsuario) Color(0xFF01579B) else Color(0xFF2E7D32))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(mensaje, fontSize = 12.sp, color = Color(0xFF002B49))
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = promptTexto,
                        onValueChange = { promptTexto = it },
                        placeholder = { Text("Escribe tu consulta o presiona Hablar...", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-PE")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta tu consulta para la IA...")
                                }
                                try {
                                    vozLauncher.launch(intent)
                                } catch (_: Exception) {
                                    historialChat.add("Sistema" to "El reconocimiento de voz no está disponible en este dispositivo.")
                                }
                            },
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text("Hablar (Voz)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                        }

                        Button(
                            onClick = {
                                val pregunta = promptTexto.trim()
                                if (pregunta.isNotBlank() && !cargandoIA) {
                                    historialChat.add("Tú" to pregunta)
                                    promptTexto = ""
                                    cargandoIA = true
                                    scope.launch {
                                        val resumenDatos = buildString { if (esAdminGeneral(user)) { val p = context.getSharedPreferences("tecsup_pensiones_prefs", android.content.Context.MODE_PRIVATE); val defDeuda = setOf("Mateo Alejandro Quispe", "Camila Torres", "Brayan Mamani"); val als = obtenerCursosParaUsuario(user).flatMap { obtenerAlumnosPorCurso(it.codigo, it.carreraAsociada) }.distinct().sorted(); val cals = obtenerCalificacionesMemoria(user); appendLine("RESUMEN GLOBAL TODOS LOS ALUMNOS (PENSIONES SEM 1-6 Y NOTAS):"); als.forEach { nom -> val cuotasPend = (0..3).filter { idx -> !p.getBoolean("$nom|$idx", if (idx < 3) true else !defDeuda.contains(nom)) }.map { "Cuota${it+1}" }; val est = if (cuotasPend.isEmpty()) "AL_DIA(4/4)" else "DEBE_${cuotasPend.joinToString("+")}(S/${cuotasPend.size*850})"; val minCurso = cals.mapNotNull { c -> val a = c.alumnosCalificaciones.firstOrNull { it.nombreAlumno == nom } ?: return@mapNotNull null; val pr = a.nota1*0.3 + a.nota2*0.2 + a.nota3*0.2 + a.nota4*0.2 + a.nota5*0.1; "${c.curso.take(18)}:${String.format("%.1f", pr)}" }.joinToString(","); appendLine("- $nom | Pensión:$est | Notas:[$minCurso]") } };
                                            val notasGuardadas = repo.obtenerMapaNotasGuardadas()
                                            val asisGuardadas = repo.obtenerMapaAsistenciasGuardadas()
                                            val pEst = context.getSharedPreferences("tecsup_pensiones_prefs", android.content.Context.MODE_PRIVATE)
                                            val defDeudaEst = setOf("Mateo Alejandro Quispe", "Camila Torres", "Brayan Mamani")
                                            if (!esAdminGeneral(user) && !esProfesorAdmin(user) && !esProfesorNormal(user)) {
                                                val pendientesEst = (0..3).filter { idx -> !pEst.getBoolean("${user.nombreCompleto}|$idx", if (idx < 3) true else !defDeudaEst.contains(user.nombreCompleto)) }.map { "Cuota ${it + 1}" }
                                                appendLine("ESTADO PENSIÓN ESTUDIANTE: ${if (pendientesEst.isEmpty()) "Al día (4/4 cuotas pagadas)" else "Debe ${pendientesEst.joinToString(", ")} (S/ ${pendientesEst.size * 850}.00)"}")
                                                obtenerAsistenciasMemoria(user).forEach { cur ->
                                                    val faltas = cur.historialAlumnos.count { (sem, l) ->
                                                        val a = l.firstOrNull { it.nombreAlumno.equals(user.nombreCompleto, true) || user.nombreCompleto.contains(it.nombreAlumno, true) }
                                                        val est = asisGuardadas["${cur.codigo}|$sem|${a?.nombreAlumno ?: user.nombreCompleto}"] ?: a?.estado ?: ""
                                                        est.equals("F", true) || est.startsWith("Ausente", true) || est.startsWith("Falta", true)
                                                    }
                                                    appendLine("Asistencia ${cur.curso}: $faltas faltas de 16 sesiones del ciclo (corte semana ${cur.historialAlumnos.size} de 16 - límite DPI 30%)")
                                                }
                                            }
                                            obtenerCalificacionesMemoria(user).forEach { c ->
                                                appendLine("Curso: ${c.curso} (${c.codigo}) - Docente: ${c.docenteAsignado}")
                                                c.alumnosCalificaciones.forEach { al ->
                                                    val g = notasGuardadas["${c.codigo}|${al.nombreAlumno}"]
                                                    val prom = if (g != null) (g.nota1 * 0.30 + g.nota2 * 0.20 + g.nota3 * 0.20 + g.nota4 * 0.20 + g.nota5 * 0.10) else al.calcularPromedioFinal()
                                                    appendLine("  - Alumno: ${al.nombreAlumno} | Promedio: ${String.format("%.2f", prom)} (${if (prom >= 13.0) "Aprobado" else "En riesgo / Desaprobado"})")
                                                }
                                            }
                                        }
                                        val res = repo.consultarAsistenteIA(pregunta, user.rol ?: "ESTUDIANTE", user.carrera, resumenDatos)
                                        cargandoIA = false
                                        res.onSuccess { resp ->
                                            historialChat.add("IA TecsupPlus (Groq)" to resp)
                                        }.onFailure { err ->
                                            historialChat.add("IA TecsupPlus (Offline/Aviso)" to "No se pudo conectar con Groq (${err.message}). Verifica tu internet.")
                                        }
                                    }
                                }
                            },
                            enabled = !cargandoIA && promptTexto.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD)),
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text(if (cargandoIA) "Pensando..." else "Enviar a IA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PerfilYAwardView(user: UsuarioEntity) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()

    var bio by remember { mutableStateOf("") }
    var githubUrl by remember { mutableStateOf("") }
    var youtubeUrl by remember { mutableStateOf("") }
    var googleUrl by remember { mutableStateOf("") }
    var linkedinUrl by remember { mutableStateOf("") }
    var fotoUri by remember { mutableStateOf("") }
    var galeriaFotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var minutosConcentracion by remember { mutableStateOf(0) }
    var arcadeRecord by remember { mutableStateOf(0) }
    var guardadoOk by remember { mutableStateOf(false) }

    var comentarios by remember { mutableStateOf<List<com.tecsup.tecsupplus.data.local.ComentarioMuroEntity>>(emptyList()) }
    var nuevoComentario by remember { mutableStateOf("") }

    val pickerFotoPerfil = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) fotoUri = uri.toString()
    }
    val pickerGaleria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) galeriaFotos = galeriaFotos + uri.toString()
    }

    LaunchedEffect(user.username) {
        val extra = db.extraDao().obtenerPerfilExtra(user.username)
        if (extra != null) {
            bio = extra.bio
            githubUrl = extra.githubUrl
            youtubeUrl = extra.youtubeUrl
            googleUrl = extra.googleUrl
            linkedinUrl = extra.linkedinUrl
            fotoUri = extra.fotoPerfilUri
            minutosConcentracion = extra.minutosConcentracion
            arcadeRecord = extra.arcadeHighScore
        }
        comentarios = db.extraDao().obtenerComentariosPerfil(user.username)
    }

        val esEstudiantePerfil = !esAdminGeneral(user) && !esProfesorAdmin(user) && !esProfesorNormal(user)
    val insignias = listOf(
        Triple("🏆 Madrugador", "Asistir a primera hora 5 semanas seguidas", true),
        Triple("🧠 Atento", "Quedar en el Top 3 del reto cognitivo", true),
        Triple("⚡ Puntualidad Extrema", "Entregar laboratorios antes del límite", true),
        Triple("🎯 Mente Enfocada", "Sesiones en Modo Examen ($minutosConcentracion min)", minutosConcentracion > 0)
    )

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF002B49))) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(user.nombreCompleto, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                    Text(
                        text = if (esEstudiantePerfil) "Rol: ${user.rol} | Carrera: ${user.carrera ?: "Institucional"} | Récord Arcade: $arcadeRecord pts"
                        else "Rol: ${user.rol} | Área: ${user.carrera ?: "Administración Central"} | Sede Arequipa",
                        fontSize = 11.sp,
                        color = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickerFotoPerfil.launch("image/*") }) {
                            Text(if (fotoUri.isBlank()) "Subir Foto Perfil" else "Cambiar Foto Perfil", fontSize = 10.sp, color = Color.White)
                        }
                        OutlinedButton(onClick = { pickerGaleria.launch("image/*") }) {
                            Text("+ Añadir Foto Galería (${galeriaFotos.size})", fontSize = 10.sp, color = Color(0xFFFFD54F))
                        }
                    }
                }
            }
        }

        // Insignias y Logros solo para Estudiantes
        if (esEstudiantePerfil) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Insignias y Logros Desbloqueados (${insignias.count { it.third }}/${insignias.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                        insignias.forEach { (nombre, desc, desbloqueada) ->
                            Surface(
                                color = if (desbloqueada) Color(0xFFFFF8E1) else Color(0xFFF5F5F5),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(nombre, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF3E2723))
                                        Text(desc, fontSize = 10.sp, color = Color.DarkGray)
                                    }
                                    Text(if (desbloqueada) "OBTENIDA" else "BLOQUEADA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (desbloqueada) Color(0xFF2E7D32) else Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Edición de Descripción y Enlaces (GitHub, YouTube, Google, LinkedIn)
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personalizar Perfil y Redes Profesionales", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                    OutlinedTextField(value = bio, onValueChange = { bio = it; guardadoOk = false }, label = { Text("Descripción / Biografía", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = githubUrl, onValueChange = { githubUrl = it; guardadoOk = false }, label = { Text("Enlace GitHub (https://github.com/...)", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = youtubeUrl, onValueChange = { youtubeUrl = it; guardadoOk = false }, label = { Text("Enlace YouTube", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = googleUrl, onValueChange = { googleUrl = it; guardadoOk = false }, label = { Text("Enlace Google / Portafolio", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = linkedinUrl, onValueChange = { linkedinUrl = it; guardadoOk = false }, label = { Text("Enlace LinkedIn", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            scope.launch {
                                db.extraDao().guardarPerfilExtra(
                                    com.tecsup.tecsupplus.data.local.PerfilUsuarioExtraEntity(
                                        username = user.username,
                                        bio = bio,
                                        githubUrl = githubUrl,
                                        youtubeUrl = youtubeUrl,
                                        googleUrl = googleUrl,
                                        linkedinUrl = linkedinUrl,
                                        fotoPerfilUri = fotoUri,
                                        minutosConcentracion = minutosConcentracion,
                                        arcadeHighScore = arcadeRecord
                                    )
                                )
                                guardadoOk = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Perfil y Redes en Room DB", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    if (guardadoOk) {
                        Text("Perfil actualizado permanentemente.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }

        // Muro de Comentarios para Alumnos, Docentes y Admins
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Muro de Comentarios Académicos", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0277BD))
                    OutlinedTextField(
                        value = nuevoComentario,
                        onValueChange = { nuevoComentario = it },
                        placeholder = { Text("Escribe un comentario o reconocimiento...", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (nuevoComentario.isNotBlank()) {
                                val textoLimpio = nuevoComentario.trim()
                                nuevoComentario = ""
                                scope.launch {
                                    val fecha = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                                    db.extraDao().agregarComentario(
                                        com.tecsup.tecsupplus.data.local.ComentarioMuroEntity(
                                            perfilObjetivoUsername = user.username,
                                            autorNombre = user.nombreCompleto,
                                            autorRol = user.rol ?: "USUARIO",
                                            texto = textoLimpio,
                                            fecha = fecha
                                        )
                                    )
                                    comentarios = db.extraDao().obtenerComentariosPerfil(user.username)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0277BD)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publicar Comentario", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    comentarios.forEach { com ->
                        Surface(color = Color(0xFFF8F9FA), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${com.autorNombre} (${com.autorRol}) • ${com.fecha}", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color(0xFF0277BD))
                                Text(com.texto, fontSize = 12.sp, color = Color.DarkGray)
                            }
                        }
                    }
                }
            }
        }
    }
}
