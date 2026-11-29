package com.example.etps1

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad Room que representa una incidencia persistida localmente (Semana 18).
 */
@Entity
data class Incidencia(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titulo: String,
    val descripcion: String,
    val prioridad: String
)
