package com.example.etps1

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla RegistroIncidencias conectado a Room (Semana 18).
 * Gestiona el estado del formulario, inserta incidencias mediante viewModelScope.launch
 * y expone el flujo reactivo listar() desde IncidenciaDao.
 */
class IncidenciaViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: IncidenciaDao = AppDatabase.getInstance(application).incidenciaDao()

    val incidenciasGuardadas: Flow<List<Incidencia>> = dao.listar()

    var titulo: String = ""
        private set

    var descripcion: String = ""
        private set

    var prioridad: String = PRIORITY_MEDIUM
        private set

    var reportePreparado: Boolean = false
        private set

    init {
        Log.d(TAG_VIEWMODEL, "IncidenciaViewModel creado (instancia=${hashCode()})")
    }

    fun actualizarTitulo(valor: String) {
        if (titulo != valor) {
            titulo = valor
            if (reportePreparado) {
                reportePreparado = false
            }
        }
    }

    fun actualizarDescripcion(valor: String) {
        if (descripcion != valor) {
            descripcion = valor
            if (reportePreparado) {
                reportePreparado = false
            }
        }
    }

    fun seleccionarPrioridad(nuevaPrioridad: String): Boolean {
        if (prioridad != nuevaPrioridad) {
            prioridad = nuevaPrioridad
            if (reportePreparado) {
                reportePreparado = false
            }
            Log.d(TAG_VIEWMODEL, "Evento seleccionarPrioridad -> '$prioridad'")
            return true
        }
        return false
    }

    fun guardarIncidencia(): Boolean {
        titulo = titulo.trim()
        descripcion = descripcion.trim()
        val valido = titulo.isNotEmpty() && descripcion.isNotEmpty()
        reportePreparado = valido

        if (valido) {
            val nuevaIncidencia = Incidencia(
                titulo = titulo,
                descripcion = descripcion,
                prioridad = prioridad
            )
            viewModelScope.launch {
                dao.insertar(nuevaIncidencia)
                Log.d(
                    TAG_ROOM,
                    "Incidencia guardada en Room: titulo='${nuevaIncidencia.titulo}', prioridad='${nuevaIncidencia.prioridad}'"
                )
            }
        }
        return valido
    }

    override fun onCleared() {
        super.onCleared()
        Log.d(TAG_VIEWMODEL, "IncidenciaViewModel destruido (onCleared, instancia=${hashCode()})")
    }

    companion object {
        private const val TAG_VIEWMODEL = "TPIS1_VIEWMODEL"
        private const val TAG_ROOM = "TPIS1_ROOM"
        const val PRIORITY_LOW = "Baja"
        const val PRIORITY_MEDIUM = "Media"
        const val PRIORITY_HIGH = "Alta"
    }
}
