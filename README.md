# TecsupPlus · Ecosistema Institucional y Simulador de Mérito Académico

Plataforma móvil nativa para **Tecsup Campus Arequipa** desarrollada en **Kotlin** y **Jetpack Compose** con persistencia local en **Room Database**. A diferencia de un visor pasivo de notas, **TecsupPlus** integra en un mismo flujo a estudiantes, becados, docentes, coordinación y administración para combatir el conformismo académico (*"aprobar con 13.0"*) mediante simulación en vivo de impacto económico, retención de becas y alertas preventivas.

**Tecsup · Diseño y Desarrollo de Software · Campus Arequipa · 2026-2**

---

## Módulos Principales

| Módulo | Descripción funcional |
| :--- | :--- |
| **Multirrol Institucional (5 roles)** | Vistas, permisos y navegación adaptados para **Admin**, **Coordinación/Secretaría**, **Docente**, **Estudiante Regular** y **Alumno Becado**. |
| **Simulador de Mérito y Anti-Conformismo** | Proyección ponderada en tiempo real ($30\% + 20\% + 20\% + 20\% + 10\%$) con botón rápido **"Simular 13.0"**, alertas de retención **Beca 18/Talento ($\ge 14.5$)**, filtro de empleabilidad ($\ge 15.0$) y **20 % de descuento en pensión ($\ge 16.5$)**. |
| **Gestión Docente y Carga Masiva (.CSV)** | Registro de asistencias por semana y carga masiva de calificaciones desde archivos **Excel (`.CSV`)** con sincronización inmediata en Room DB. |
| **Alerta Preventiva DPI (Regla 30 %)** | Detección temprana de inasistencias críticas para evitar desaprobación por límite de faltas. |
| **Horarios Dinámicos y Google Calendar** | Matriz semanal y vista por día con **edición en vivo de día, hora y aula** para Admin/Coordinación y exportación directa a Google Calendar. |
| **Mapa Interactivo Campus Arequipa** | Ubicación de pabellones, aulas y laboratorios del campus con búsqueda rápida. |
| **Exportación Oficial (PDF y CSV)** | Generación nativa de **Constancia de Rendimiento en PDF** (`PdfDocument`) y reporte consolidado en **Excel (`.CSV`)**. |
| **Asistente Académico con IA** | Copiloto integrado para consultas de rendimiento y recomendaciones de estudio personalizadas. |

---

## Arquitectura, Pruebas y CI/CD

* **Lenguaje y UI:** Kotlin + Jetpack Compose (Material Design 3) bajo patrón **MVVM** (`StateFlow`).
* **Persistencia Local:** Room Database (`AppDatabase`) con precarga sincronizada de usuarios, notas y asistencias.
* **Pruebas Unitarias:** Suite JUnit (`SimuladorMeritoTest`) que valida ponderación oficial, umbral de Beca 18 (`14.5`) y beneficio de descuento en pensión (`16.5`).
* **Integración Continua:** Workflow automatizado en `.github/workflows/android.yml` (GitHub Actions) que ejecuta `./gradlew testDebugUnitTest` y compila el APK en cada `push`.

---

## Instalación y Ejecución

**Requisitos:** Android Studio Ladybug o superior, JDK 17 y SDK de Android 34+.

```bash
git clone [https://github.com/tu-usuario/proyecto-tecsu.git](https://github.com/tu-usuario/proyecto-tecsu.git)
cd proyecto-tecsu
./gradlew testDebugUnitTest






