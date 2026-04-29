package com.klusar.llamadasno.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.klusar.llamadasno.R
import com.klusar.llamadasno.data.database.WorkRecordEntity
import com.klusar.llamadasno.utils.DateUtils

/**
 * Adapter para la lista de registros de horas trabajadas.
 * Usa ListAdapter con DiffUtil para actualizaciones eficientes.
 */
class WorkRecordsAdapter(
    private val onEditClick: (WorkRecordEntity) -> Unit,
    private val onDeleteClick: (WorkRecordEntity) -> Unit
) : ListAdapter<WorkRecordEntity, WorkRecordsAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_work_record, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvFecha: TextView = itemView.findViewById(R.id.tvFecha)
        private val tvHorasNormales: TextView = itemView.findViewById(R.id.tvHorasNormales)
        private val tvHorasExtras: TextView = itemView.findViewById(R.id.tvHorasExtras)
        private val tvPago: TextView = itemView.findViewById(R.id.tvPago)
        private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

        fun bind(record: WorkRecordEntity) {
            // Formatear fecha
            tvFecha.text = DateUtils.formatDate(record.fecha)
            
            // Mostrar horas normales y extras netas
            tvHorasNormales.text = "N: ${record.horasNormalesNetas}h"
            tvHorasExtras.text = "E: ${record.horasExtrasNetas}h"
            
            // Mostrar pago total formateado
            tvPago.text = String.format("%.2f €", record.pagoDiario)
            
            // Click listeners
            btnEdit.setOnClickListener {
                onEditClick(record)
            }
            
            btnDelete.setOnClickListener {
                onDeleteClick(record)
            }
        }
    }

    /**
     * DiffUtil para calcular diferencias eficientemente entre listas.
     */
    private class DiffCallback : DiffUtil.ItemCallback<WorkRecordEntity>() {
        override fun areItemsTheSame(oldItem: WorkRecordEntity, newItem: WorkRecordEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: WorkRecordEntity, newItem: WorkRecordEntity): Boolean {
            return oldItem == newItem
        }
    }
}
