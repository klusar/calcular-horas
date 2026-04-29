package com.klusar.llamadasno.ui.fragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.klusar.llamadasno.R
import com.klusar.llamadasno.ui.viewmodel.AddEditViewModel
import com.klusar.llamadasno.utils.DateUtils
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * DialogFragment para añadir o editar un registro de horas trabajadas.
 * 
 * Características:
 * - Selector de fecha con DatePicker
 * - Campos para horas normales y extras
 * - Cálculo en tiempo real del pago y horas netas
 * - Validaciones antes de guardar
 */
class AddEditRecordDialogFragment : DialogFragment() {

    private val viewModel: AddEditViewModel by activityViewModels()

    private lateinit var tvFechaSeleccionada: TextView
    private lateinit var etHorasNormales: TextInputEditText
    private lateinit var etHorasExtras: TextInputEditText
    private lateinit var tvHorasNormalesNetas: TextView
    private lateinit var tvHorasExtrasNetas: TextView
    private lateinit var tvDescansoAplicado: TextView
    private lateinit var tvPagoTotal: TextView
    private lateinit var tvError: TextView
    private lateinit var cardFecha: MaterialCardView
    private lateinit var btnSave: MaterialButton
    private lateinit var btnCancel: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.Theme_HorasTrabajadas)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_add_edit, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupListeners()
        observeState()
    }

    private fun initViews(view: View) {
        tvFechaSeleccionada = view.findViewById(R.id.tvFechaSeleccionada)
        etHorasNormales = view.findViewById(R.id.etHorasNormales)
        etHorasExtras = view.findViewById(R.id.etHorasExtras)
        tvHorasNormalesNetas = view.findViewById(R.id.tvHorasNormalesNetas)
        tvHorasExtrasNetas = view.findViewById(R.id.tvHorasExtrasNetas)
        tvDescansoAplicado = view.findViewById(R.id.tvDescansoAplicado)
        tvPagoTotal = view.findViewById(R.id.tvPagoTotal)
        tvError = view.findViewById(R.id.tvError)
        cardFecha = view.findViewById(R.id.cardFecha)
        btnSave = view.findViewById(R.id.btnSave)
        btnCancel = view.findViewById(R.id.btnCancel)
    }

    private fun setupListeners() {
        // Selector de fecha
        cardFecha.setOnClickListener {
            showDatePicker()
        }

        // Campos de texto con listeners para cálculo en tiempo real
        etHorasNormales.setOnTextChangedListener {
            viewModel.setHorasNormales(it ?: "")
        }

        etHorasExtras.setOnTextChangedListener {
            viewModel.setHorasExtras(it ?: "")
        }

        // Botón guardar
        btnSave.setOnClickListener {
            viewModel.saveRecord()
        }

        // Botón cancelar
        btnCancel.setOnClickListener {
            dismiss()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // Actualizar UI con el estado
                    tvFechaSeleccionada.text = DateUtils.formatDate(state.fechaTimestamp)
                    
                    state.calculoResultado?.let { result ->
                        tvHorasNormalesNetas.text = String.format("%.2f h", result.horasNormalesNetas)
                        tvHorasExtrasNetas.text = String.format("%.2f h", result.horasExtrasNetas)
                        tvDescansoAplicado.text = String.format("%.0f min", result.descansoAplicadoMinutos)
                        tvPagoTotal.text = String.format("%.2f €", result.pagoTotal)
                    }

                    // Mostrar error si existe
                    if (state.errorMessage != null) {
                        tvError.text = state.errorMessage
                        tvError.visibility = View.VISIBLE
                    } else {
                        tvError.visibility = View.GONE
                    }

                    // Habilitar/deshabilitar botón guardar
                    btnSave.isEnabled = state.isValid && !state.isSaving

                    // Mostrar éxito y cerrar diálogo
                    if (state.showSuccess) {
                        viewModel.resetSuccessState()
                        dismiss()
                    }
                }
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = viewModel.uiState.value.fechaTimestamp

        val datePicker = DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                viewModel.setFechaTimestamp(selectedCalendar.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        
        datePicker.datePicker.maxDate = System.currentTimeMillis()
        datePicker.show()
    }

    override fun getDialog(): android.app.Dialog {
        val dialog = super.getDialog()
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return dialog!!
    }
}

// Extension function para监听 cambios en TextInputEditText
fun TextInputEditText.setOnTextChangedListener(listener: (String?) -> Unit) {
    addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            listener(s?.toString())
        }
        override fun afterTextChanged(s: android.text.Editable?) {}
    })
}
