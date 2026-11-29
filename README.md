# Registro de Incidencias

Aplicación Android académica en Kotlin que cierra técnicamente el proyecto **RegistroIncidencias** integrando formulario reactivo, monitoreo de sensores en tiempo real, bitácora del ciclo de vida, separación de estado con **`ViewModel`** y **persistencia local con Room 2.x** (`Entity`, `DAO` y `RoomDatabase` Singleton).

Este avance corresponde a la **Semana 18: Actividad de Integración Final — Persistencia local y preparación del proyecto final** de la asignatura **Técnicas de Producción Industrial de Software I** (Ciclo 02-2026).

---

## Persistencia Local con Room 2.x (Semana 18)

Se implementó la capa de base de datos SQLite mediante la familia **`androidx.room` (2.8.4)** con **KSP (2.3.6)** sin habilitar consultas en el hilo principal:

- **[`Incidencia.kt`](app/src/main/java/com/example/etps1/Incidencia.kt) (`@Entity`):** Modela la tabla `Incidencia` con `id` autogenerado (`@PrimaryKey(autoGenerate = true)`), `titulo`, `descripcion` y `prioridad`.
- **[`IncidenciaDao.kt`](app/src/main/java/com/example/etps1/IncidenciaDao.kt) (`@Dao`):** Expone `@Insert suspend fun insertar(incidencia: Incidencia)` y `@Query("SELECT * FROM Incidencia ORDER BY id DESC") fun listar(): Flow<List<Incidencia>>`.
- **[`AppDatabase.kt`](app/src/main/java/com/example/etps1/AppDatabase.kt) (`@Database`):** Base de datos `RoomDatabase` con patrón **Singleton** (`AppDatabase.getInstance(context.applicationContext)`) mediante `Room.databaseBuilder(...)`.
- **Conexión UI ↔ ViewModel ↔ Room:** [`IncidenciaViewModel`](app/src/main/java/com/example/etps1/IncidenciaViewModel.kt) inserta incidencias en segundo plano usando `viewModelScope.launch` y expone `incidenciasGuardadas: Flow<List<Incidencia>>`, recolectado por [`MainActivity`](app/src/main/java/com/example/etps1/MainActivity.kt) con `lifecycleScope.launch` + `repeatOnLifecycle(Lifecycle.State.STARTED)`.

---

## Arquitectura del Proyecto

| Capa | Archivo | Responsabilidad |
| :--- | :--- | :--- |
| **UI (`Activity`)** | `MainActivity.kt` + `activity_main.xml` | Renderiza el formulario, la tarjeta **Incidencias guardadas (Room)**, el tablero de sensores y reenvía eventos al `ViewModel`. |
| **Estado (`ViewModel`)** | `IncidenciaViewModel.kt` | Mantiene el estado del formulario ante rotaciones, valida campos, inserta en Room vía `viewModelScope.launch` y expone el `Flow` de incidencias. |
| **Persistencia (`Room`)** | `Incidencia.kt`, `IncidenciaDao.kt`, `AppDatabase.kt` | Almacenamiento local persistente en SQLite que sobrevive al cierre forzado y reapertura de la aplicación. |

---

## Cómo Filtrar Trazas en Logcat

```text
package:com.example.etps1 (tag:TPIS1_ROOM | tag:TPIS1_VIEWMODEL | tag:TPIS1_LIFECYCLE)
```

---

## Cómo Compilar y Ejecutar

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
```

---

## Datos del Estudiante

- **Estudiante:** HENRY EDMUNDO RODRÍGUEZ ÁVALOS
- **Carnet:** 2908092023
- **Sección:** 01
- **Repositorio:** [Control_Incidencias en GitHub](https://github.com/Edmundozsvoz/Control_Incidencias)
- **Rama:** `main`
