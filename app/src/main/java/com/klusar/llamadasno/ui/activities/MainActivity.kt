package com.klusar.llamadasno.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.klusar.llamadasno.R
import com.klusar.llamadasno.data.database.AppDatabase
import com.klusar.llamadasno.data.repository.SettingsRepository
import com.klusar.llamadasno.data.repository.WorkRepository
import com.klusar.llamadasno.ui.adapters.WorkRecordsAdapter
import com.klusar.llamadasno.ui.fragments.AddEditRecordDialogFragment
import com.klusar.llamadasno.ui.viewmodel.MainViewModel
import com.klusar.llamadasno.ui.viewmodel.MainViewModelFactory
import com.klusar.llamadasno.utils.DateUtils
import kotlinx.coroutines.launch

/**
 * Actividad principal de la aplicación.
 * 
 * Muestra:
 * - Resúmenes de semana, mes y año con barras de progreso
 * - Lista de registros recientes
 * - Botón flotante para añadir nuevo registro
 * - Botón para ir a configuración
 */
class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    
    // Views de resúmenes
    private lateinit var tvWeekDates: TextView
    private lateinit var tvWeekHorasNormales: TextView
    private lateinit var tvWeekHorasExtras: TextView
    private lateinit var tvWeekPagoTotal: TextView
    private lateinit var progressWeek: ProgressBar
    private lateinit var tvWeekObjetivo: TextView
    
    private lateinit var tvMonthDates: TextView
    private lateinit var tvMonthPagoTotal: TextView
    private lateinit var progressMonth: ProgressBar
    private lateinit var tvMonthObjetivo: TextView
    
    private lateinit var tvYearDates: TextView
    private lateinit var tvYearPagoTotal: TextView
    private lateinit var progressYear: ProgressBar
    private lateinit var tvYearObjetivo: TextView
    
    // RecyclerView para lista de registros
    private lateinit var recyclerViewRecords: RecyclerView
    private lateinit var tvNoRecords: TextView
    private lateinit var adapter: WorkRecordsAdapter
    
    // Botones de navegación
    private lateinit var btnWeekPrevious: ImageButton
    private lateinit var btnWeekNext: ImageButton
    private lateinit var btnMonthPrevious: ImageButton
    private lateinit var btnMonthNext: ImageButton
    private lateinit var btnYearPrevious: ImageButton
    private lateinit var btnYearNext: ImageButton
    
    // Botones de acción
    private lateinit var fabAddRecord: FloatingActionButton
    private lateinit var btnSettings: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        setupViewModel()
        initViews()
        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeState()
    }

    private fun setupViewModel() {
        val database = AppDatabase.getDatabase(application)
        val workRepository = WorkRepository(database.workRecordDao())
        val settingsRepository = SettingsRepository(application)
        
        val factory = MainViewModelFactory(workRepository, settingsRepository)
        viewModel = viewModels { factory }.value
    }

    private fun initViews() {
        // Semana
        tvWeekDates = findViewById(R.id.tvWeekDates)
        tvWeekHorasNormales = findViewById(R.id.tvWeekHorasNormales)
        tvWeekHorasExtras = findViewById(R.id.tvWeekHorasExtras)
        tvWeekPagoTotal = findViewById(R.id.tvWeekPagoTotal)
        progressWeek = findViewById(R.id.progressWeek)
        tvWeekObjetivo = findViewById(R.id.tvWeekObjetivo)
        btnWeekPrevious = findViewById(R.id.btnWeekPrevious)
        btnWeekNext = findViewById(R.id.btnWeekNext)
        
        // Mes
        tvMonthDates = findViewById(R.id.tvMonthDates)
        tvMonthPagoTotal = findViewById(R.id.tvMonthPagoTotal)
        progressMonth = findViewById(R.id.progressMonth)
        tvMonthObjetivo = findViewById(R.id.tvMonthObjetivo)
        btnMonthPrevious = findViewById(R.id.btnMonthPrevious)
        btnMonthNext = findViewById(R.id.btnMonthNext)
        
        // Año
        tvYearDates = findViewById(R.id.tvYearDates)
        tvYearPagoTotal = findViewById(R.id.tvYearPagoTotal)
        progressYear = findViewById(R.id.progressYear)
        tvYearObjetivo = findViewById(R.id.tvYearObjetivo)
        btnYearPrevious = findViewById(R.id.btnYearPrevious)
        btnYearNext = findViewById(R.id.btnYearNext)
        
        // RecyclerView y botones
        recyclerViewRecords = findViewById(R.id.recyclerViewRecords)
        tvNoRecords = findViewById(R.id.tvNoRecords)
        fabAddRecord = findViewById(R.id.fabAddRecord)
        btnSettings = findViewById(R.id.btnSettings)
    }

    private fun setupToolbar() {
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
    }

    private fun setupRecyclerView() {
        adapter = WorkRecordsAdapter(
            onEditClick = { record ->
                showEditDialog(record.id)
            },
            onDeleteClick = { record ->
                confirmDelete(record.id)
            }
        )
        
        recyclerViewRecords.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupListeners() {
        // Navegación semanal
        btnWeekPrevious.setOnClickListener { viewModel.previousWeek() }
        btnWeekNext.setOnClickListener { viewModel.nextWeek() }
        
        // Navegación mensual
        btnMonthPrevious.setOnClickListener { viewModel.previousMonth() }
        btnMonthNext.setOnClickListener { viewModel.nextMonth() }
        
        // Navegación anual
        btnYearPrevious.setOnClickListener { viewModel.previousYear() }
        btnYearNext.setOnClickListener { viewModel.nextYear() }
        
        // FAB Añadir registro
        fabAddRecord.setOnClickListener {
            showAddDialog()
        }
        
        // Botón Configuración
        btnSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updateWeekSummary(state)
                    updateMonthSummary(state)
                    updateYearSummary(state)
                    updateRecordsList(state)
                }
            }
        }
    }

    private fun updateWeekSummary(state: com.klusar.llamadasno.ui.viewmodel.MainUiState) {
        tvWeekDates.text = "${DateUtils.formatDate(state.currentWeekStart)} - ${DateUtils.formatDate(DateUtils.getEndOfWeek(state.currentWeekStart))}"
        tvWeekHorasNormales.text = String.format("%.2f h", state.weekHorasNormalesNetas)
        tvWeekHorasExtras.text = String.format("%.2f h", state.weekHorasExtrasNetas)
        tvWeekPagoTotal.text = String.format("%.2f €", state.weekPagoTotal)
        progressWeek.progress = (state.weekProgreso.coerceIn(0f, 1f) * 100).toInt()
        tvWeekObjetivo.text = String.format("%.2f / %.2f h", state.weekHorasNormalesNetas, state.weekObjetivoHoras)
    }

    private fun updateMonthSummary(state: com.klusar.llamadasno.ui.viewmodel.MainUiState) {
        tvMonthDates.text = DateUtils.formatDate(state.currentMonthStart)
        tvMonthPagoTotal.text = String.format("%.2f €", state.monthPagoTotal)
        progressMonth.progress = (state.monthProgreso.coerceIn(0f, 1f) * 100).toInt()
        tvMonthObjetivo.text = String.format("%.2f / %.2f h", state.monthHorasNormalesNetas, state.monthObjetivoHoras)
    }

    private fun updateYearSummary(state: com.klusar.llamadasno.ui.viewmodel.MainUiState) {
        tvYearDates.text = DateUtils.formatDate(state.currentYearStart)
        tvYearPagoTotal.text = String.format("%.2f €", state.yearPagoTotal)
        progressYear.progress = (state.yearProgreso.coerceIn(0f, 1f) * 100).toInt()
        tvYearObjetivo.text = String.format("%.2f / %.2f h", state.yearHorasNormalesNetas, state.yearObjetivoHoras)
    }

    private fun updateRecordsList(state: com.klusar.llamadasno.ui.viewmodel.MainUiState) {
        adapter.submitList(state.allRecords)
        
        if (state.allRecords.isEmpty()) {
            tvNoRecords.visibility = View.VISIBLE
            recyclerViewRecords.visibility = View.GONE
        } else {
            tvNoRecords.visibility = View.GONE
            recyclerViewRecords.visibility = View.VISIBLE
        }
    }

    private fun showAddDialog() {
        AddEditRecordDialogFragment().show(supportFragmentManager, "AddEditDialog")
    }

    private fun showEditDialog(recordId: Int) {
        val dialog = AddEditRecordDialogFragment()
        val args = Bundle()
        args.putInt("record_id", recordId)
        dialog.arguments = args
        dialog.show(supportFragmentManager, "AddEditDialog")
    }

    private fun confirmDelete(recordId: Int) {
        Snackbar.make(findViewById(android.R.id.content), "¿Eliminar este registro?", Snackbar.LENGTH_LONG)
            .setAction("Eliminar") {
                viewModel.deleteRecord(recordId)
            }
            .show()
    }
}
