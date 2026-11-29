package com.example.etps1

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    // ── Form views ──────────────────────────────────────────────────────────
    private lateinit var titleInputLayout: TextInputLayout
    private lateinit var descriptionInputLayout: TextInputLayout
    private lateinit var titleInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var statusText: TextView
    private lateinit var statusDetailText: TextView
    private lateinit var savedIncidentsCountText: TextView
    private lateinit var savedIncidentsListText: TextView

    // ── Priority views ───────────────────────────────────────────────────────
    private lateinit var cardPriorityLow: MaterialCardView
    private lateinit var cardPriorityMedium: MaterialCardView
    private lateinit var cardPriorityHigh: MaterialCardView
    private lateinit var textPriorityLow: TextView
    private lateinit var textPriorityMedium: TextView
    private lateinit var textPriorityHigh: TextView

    // ── Sensor views ─────────────────────────────────────────────────────────
    private lateinit var sensorStatusChip: TextView
    private lateinit var sensorMotionText: TextView
    private lateinit var sensorXText: TextView
    private lateinit var sensorYText: TextView
    private lateinit var sensorZText: TextView
    private lateinit var proximityStatusChip: TextView
    private lateinit var proximityInterpretationText: TextView
    private lateinit var proximityValue: TextView

    // ── ViewModel de la pantalla (Semana 16) ─────────────────────────────────
    private lateinit var viewModel: IncidenciaViewModel

    // ── Sensor state ─────────────────────────────────────────────────────────
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null
    private var accelerometerAvailable = false
    private var proximityAvailable = false

    // ── Ciclo de vida de la Activity (Semana 14) ─────────────────────────────
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_LIFECYCLE, "onCreate (savedInstanceState=${savedInstanceState != null})")
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this)[IncidenciaViewModel::class.java]

        bindViews()
        setupKeyboardActions()
        setupTactileInteractions()
        setupSensor()
        syncUiFromViewModel(savedInstanceState != null)
        observeFormState()
        observeSavedIncidents()

        findViewById<Button>(R.id.createReportButton).setOnClickListener {
            prepareReport()
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG_LIFECYCLE, "onStart")
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG_LIFECYCLE, "onRestart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG_LIFECYCLE, "onResume (sensores registrados)")
        registerSensors()
    }

    override fun onPause() {
        Log.d(TAG_LIFECYCLE, "onPause (sensores liberados)")
        unregisterSensors()
        super.onPause()
    }

    override fun onStop() {
        Log.d(TAG_LIFECYCLE, "onStop")
        super.onStop()
    }

    override fun onDestroy() {
        Log.d(TAG_LIFECYCLE, "onDestroy (isChangingConfigurations=$isChangingConfigurations)")
        super.onDestroy()
    }

    // ── View binding ──────────────────────────────────────────────────────────
    private fun bindViews() {
        titleInputLayout = findViewById(R.id.titleInputLayout)
        descriptionInputLayout = findViewById(R.id.descriptionInputLayout)
        titleInput = findViewById(R.id.titleInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        statusText = findViewById(R.id.statusText)
        statusDetailText = findViewById(R.id.statusDetailText)
        savedIncidentsCountText = findViewById(R.id.savedIncidentsCountText)
        savedIncidentsListText = findViewById(R.id.savedIncidentsListText)

        cardPriorityLow = findViewById(R.id.cardPriorityLow)
        cardPriorityMedium = findViewById(R.id.cardPriorityMedium)
        cardPriorityHigh = findViewById(R.id.cardPriorityHigh)
        textPriorityLow = findViewById(R.id.textPriorityLow)
        textPriorityMedium = findViewById(R.id.textPriorityMedium)
        textPriorityHigh = findViewById(R.id.textPriorityHigh)

        sensorStatusChip = findViewById(R.id.sensorStatusChip)
        sensorMotionText = findViewById(R.id.sensorMotionText)
        sensorXText = findViewById(R.id.sensorX)
        sensorYText = findViewById(R.id.sensorY)
        sensorZText = findViewById(R.id.sensorZ)
        proximityStatusChip = findViewById(R.id.proximityStatusChip)
        proximityInterpretationText = findViewById(R.id.proximityInterpretationText)
        proximityValue = findViewById(R.id.proximityValue)
    }

    // ── Keyboard IME actions ─────────────────────────────────────────────────
    private fun setupKeyboardActions() {
        titleInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                descriptionInput.requestFocus()
                true
            } else false
        }
        descriptionInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                prepareReport()
                true
            } else false
        }
    }

    // ── Priority tactile interaction ─────────────────────────────────────────
    private fun setupTactileInteractions() {
        cardPriorityLow.setOnClickListener { selectPriority(IncidenciaViewModel.PRIORITY_LOW) }
        cardPriorityMedium.setOnClickListener { selectPriority(IncidenciaViewModel.PRIORITY_MEDIUM) }
        cardPriorityHigh.setOnClickListener { selectPriority(IncidenciaViewModel.PRIORITY_HIGH) }
    }

    private fun selectPriority(priority: String) {
        if (viewModel.seleccionarPrioridad(priority)) {
            updatePriorityUI()
            renderFeedback()
            Toast.makeText(
                this,
                getString(R.string.priority_changed_feedback, priority),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updatePriorityUI() {
        val selectedStroke = ContextCompat.getColor(this, R.color.priority_selected_stroke)
        val selectedBg = ContextCompat.getColor(this, R.color.priority_selected_bg)
        val selectedText = ContextCompat.getColor(this, R.color.primary_blue)
        val unselectedStroke = ContextCompat.getColor(this, R.color.priority_unselected_stroke)
        val unselectedBg = ContextCompat.getColor(this, R.color.priority_unselected_bg)
        val unselectedText = ContextCompat.getColor(this, R.color.body_text)
        val density = resources.displayMetrics.density
        val stroke2dp = (2 * density).toInt()
        val stroke1dp = (1 * density).toInt()

        fun applyCard(card: MaterialCardView, label: TextView, selected: Boolean) {
            card.strokeColor = if (selected) selectedStroke else unselectedStroke
            card.strokeWidth = if (selected) stroke2dp else stroke1dp
            card.setCardBackgroundColor(if (selected) selectedBg else unselectedBg)
            label.setTextColor(if (selected) selectedText else unselectedText)
        }

        applyCard(cardPriorityLow, textPriorityLow, viewModel.prioridad == IncidenciaViewModel.PRIORITY_LOW)
        applyCard(cardPriorityMedium, textPriorityMedium, viewModel.prioridad == IncidenciaViewModel.PRIORITY_MEDIUM)
        applyCard(cardPriorityHigh, textPriorityHigh, viewModel.prioridad == IncidenciaViewModel.PRIORITY_HIGH)
    }

    // ── Sensor setup ─────────────────────────────────────────────────────────
    private fun setupSensor() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        accelerometerAvailable = accelerometer != null
        proximityAvailable = proximitySensor != null

        if (!accelerometerAvailable) {
            renderSensorUnavailable()
        }
        if (!proximityAvailable) {
            renderProximityUnavailable()
        }
    }

    private fun registerSensors() {
        if (accelerometerAvailable) {
            sensorManager.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
        if (proximityAvailable) {
            sensorManager.registerListener(
                this,
                proximitySensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    private fun unregisterSensors() {
        sensorManager.unregisterListener(this)
    }

    // ── SensorEventListener ───────────────────────────────────────────────────
    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                updateSensorUI(x, y, z)
            }
            Sensor.TYPE_PROXIMITY -> {
                val distance = event.values[0]
                updateProximityUI(distance)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { /* no-op */ }

    private fun updateSensorUI(x: Float, y: Float, z: Float) {
        sensorXText.text = "%.3f m/s²".format(x)
        sensorYText.text = "%.3f m/s²".format(y)
        sensorZText.text = "%.3f m/s²".format(z)

        // Calculate total acceleration magnitude excluding gravity
        val magnitude = sqrt((x * x + y * y + z * z).toDouble())
        val isMoving = magnitude > 12.0 // threshold above normal gravity (≈9.8 m/s²)

        val chipBg = sensorStatusChip.background as? GradientDrawable
        if (isMoving) {
            sensorMotionText.text = getString(R.string.sensor_motion)
            sensorMotionText.setTextColor(ContextCompat.getColor(this, R.color.sensor_motion_color))
            chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_motion_color))
            sensorStatusChip.text = getString(R.string.sensor_active)
        } else {
            sensorMotionText.text = getString(R.string.sensor_stable)
            sensorMotionText.setTextColor(ContextCompat.getColor(this, R.color.sensor_active_color))
            chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_active_color))
            sensorStatusChip.text = getString(R.string.sensor_active)
        }
    }

    private fun renderSensorUnavailable() {
        val chipBg = sensorStatusChip.background as? GradientDrawable
        chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_inactive_color))
        sensorStatusChip.text = getString(R.string.sensor_unavailable)
        sensorMotionText.text = getString(R.string.sensor_unavailable)
        sensorMotionText.setTextColor(ContextCompat.getColor(this, R.color.sensor_inactive_color))
        sensorXText.text = "N/A"
        sensorYText.text = "N/A"
        sensorZText.text = "N/A"
    }

    private fun updateProximityUI(distance: Float) {
        proximityValue.text = "%.1f cm".format(distance)
        val maxRange = proximitySensor?.maximumRange ?: 5.0f
        val isNear = distance < maxRange

        val chipBg = proximityStatusChip.background as? GradientDrawable
        if (isNear) {
            proximityInterpretationText.text = getString(R.string.proximity_near)
            proximityInterpretationText.setTextColor(ContextCompat.getColor(this, R.color.sensor_motion_color))
            chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_motion_color))
            proximityStatusChip.text = getString(R.string.sensor_active)
        } else {
            proximityInterpretationText.text = getString(R.string.proximity_far)
            proximityInterpretationText.setTextColor(ContextCompat.getColor(this, R.color.sensor_active_color))
            chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_active_color))
            proximityStatusChip.text = getString(R.string.sensor_active)
        }
    }

    private fun renderProximityUnavailable() {
        val chipBg = proximityStatusChip.background as? GradientDrawable
        chipBg?.setColor(ContextCompat.getColor(this, R.color.sensor_inactive_color))
        proximityStatusChip.text = getString(R.string.proximity_unavailable)
        proximityInterpretationText.text = getString(R.string.proximity_unavailable)
        proximityInterpretationText.setTextColor(ContextCompat.getColor(this, R.color.sensor_inactive_color))
        proximityValue.text = "N/A"
    }

    // ── Sincronización de UI con IncidenciaViewModel (Semana 16) ─────────────
    private fun syncUiFromViewModel(isRecreated: Boolean) {
        // Desactiva guardado automático en vistas para demostrar que el ViewModel conserva el estado
        titleInput.isSaveEnabled = false
        descriptionInput.isSaveEnabled = false

        titleInput.setText(viewModel.titulo)
        descriptionInput.setText(viewModel.descripcion)
        updatePriorityUI()
        renderFeedback()

        if (isRecreated) {
            Log.d(
                TAG_VIEWMODEL,
                "UI sincronizada tras rotacion desde ViewModel(instancia=${viewModel.hashCode()}): titulo='${viewModel.titulo}', prioridad='${viewModel.prioridad}', reportePreparado=${viewModel.reportePreparado}"
            )
        }
    }

    private fun observeFormState() {
        titleInput.doAfterTextChanged {
            val updated = it?.toString().orEmpty()
            titleInputLayout.error = null
            if (updated != viewModel.titulo) {
                viewModel.actualizarTitulo(updated)
                renderFeedback()
            }
        }
        descriptionInput.doAfterTextChanged {
            val updated = it?.toString().orEmpty()
            descriptionInputLayout.error = null
            if (updated != viewModel.descripcion) {
                viewModel.actualizarDescripcion(updated)
                renderFeedback()
            }
        }
    }

    private fun observeSavedIncidents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.incidenciasGuardadas.collect { lista ->
                    renderSavedIncidents(lista)
                }
            }
        }
    }

    private fun renderSavedIncidents(lista: List<Incidencia>) {
        Log.d(TAG_ROOM, "Flow Room -> ${lista.size} incidencia(s) recuperada(s)")
        savedIncidentsCountText.text = getString(R.string.saved_incidents_count, lista.size)
        if (lista.isEmpty()) {
            savedIncidentsListText.setText(R.string.saved_incidents_empty)
            savedIncidentsListText.setTextColor(ContextCompat.getColor(this, R.color.body_text))
        } else {
            val texto = lista.joinToString("\n\n") { item ->
                "#${item.id} · ${item.titulo} [${item.prioridad}]\n${item.descripcion}"
            }
            savedIncidentsListText.text = texto
            savedIncidentsListText.setTextColor(ContextCompat.getColor(this, R.color.title_text))
        }
    }

    private fun prepareReport() {
        viewModel.actualizarTitulo(titleInput.text?.toString().orEmpty())
        viewModel.actualizarDescripcion(descriptionInput.text?.toString().orEmpty())

        val valid = viewModel.guardarIncidencia()
        val titleOk = viewModel.titulo.isNotEmpty()
        val descOk = viewModel.descripcion.isNotEmpty()

        titleInputLayout.error = if (titleOk) null else getString(R.string.required_field_error)
        descriptionInputLayout.error = if (descOk) null else getString(R.string.required_field_error)

        renderFeedback()
        if (!valid) {
            if (!titleOk) titleInput.requestFocus() else descriptionInput.requestFocus()
            return
        }

        Toast.makeText(this, R.string.report_ready_message, Toast.LENGTH_SHORT).show()
    }

    private fun renderFeedback() {
        if (viewModel.reportePreparado) {
            statusText.text = getString(R.string.prepared_report_status, viewModel.titulo)
            statusText.setTextColor(ContextCompat.getColor(this, R.color.success_green))
            statusDetailText.text = getString(
                R.string.prepared_report_detail,
                viewModel.descripcion,
                viewModel.prioridad
            )
            statusDetailText.visibility = View.VISIBLE
        } else {
            statusText.setText(R.string.empty_report_status)
            statusText.setTextColor(ContextCompat.getColor(this, R.color.body_text))
            statusDetailText.visibility = View.GONE
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        Log.d(TAG_LIFECYCLE, "onSaveInstanceState")
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val TAG_LIFECYCLE = "TPIS1_LIFECYCLE"
        private const val TAG_VIEWMODEL = "TPIS1_VIEWMODEL"
        private const val TAG_ROOM = "TPIS1_ROOM"
    }
}
