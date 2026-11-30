package com.example.calendario

import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class RecordatorioDiaItem(
    val id: String,
    val hora: String,
    val titulo: String,
    val subtitulo: String,
    val completado: Boolean
)

class RecordatorioDiaAdapter(
    private val onToggleCompletado: (RecordatorioDiaItem) -> Unit,
    private val onItemClick: ((RecordatorioDiaItem) -> Unit)? = null
) : RecyclerView.Adapter<RecordatorioDiaAdapter.RecordatorioViewHolder>() {

    private var items: List<RecordatorioDiaItem> = emptyList()

    fun submitList(nuevosItems: List<RecordatorioDiaItem>) {
        items = nuevosItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordatorioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recordatorio_dia, parent, false)
        return RecordatorioViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordatorioViewHolder, position: Int) {
        val item = items[position]
        val esUltimo = position == items.lastIndex
        holder.bind(item, esUltimo)
    }

    override fun getItemCount(): Int = items.size

    inner class RecordatorioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvHora: TextView = itemView.findViewById(R.id.tvHoraRecordatorio)
        private val tvTitulo: TextView = itemView.findViewById(R.id.tvTituloRecordatorio)
        private val tvSubtitulo: TextView = itemView.findViewById(R.id.tvSubtituloRecordatorio)
        private val btnCheck: FrameLayout = itemView.findViewById(R.id.btnCheckRecordatorio)
        private val ivCheck: ImageView = itemView.findViewById(R.id.ivCheckRecordatorio)
        private val divisor: View = itemView.findViewById(R.id.divisorRecordatorio)

        private val colorAzul = Color.parseColor("#1176A8")
        private val colorTextoActivo = Color.parseColor("#2C353D")
        private val colorTextoCompletado = Color.parseColor("#8A949E")
        private val colorBordeCheck = Color.parseColor("#CBD5E1")

        fun bind(item: RecordatorioDiaItem, esUltimo: Boolean) {
            tvHora.text = item.hora
            tvTitulo.text = item.titulo
            tvSubtitulo.text = item.subtitulo
            divisor.visibility = if (esUltimo) View.GONE else View.VISIBLE

            if (item.completado) {
                tvTitulo.paintFlags = tvTitulo.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvTitulo.setTextColor(colorTextoCompletado)
                ivCheck.background = crearFondoCheck(relleno = colorAzul, borde = colorAzul)
                ivCheck.setImageResource(android.R.drawable.checkbox_on_background)
                ivCheck.imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            } else {
                tvTitulo.paintFlags = tvTitulo.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvTitulo.setTextColor(colorTextoActivo)
                ivCheck.background = crearFondoCheck(relleno = Color.WHITE, borde = colorBordeCheck)
                ivCheck.setImageDrawable(null)
            }

            btnCheck.setOnClickListener {
                onToggleCompletado(item)
            }

            itemView.setOnClickListener {
                onItemClick?.invoke(item)
            }
        }

        private fun crearFondoCheck(relleno: Int, borde: Int): GradientDrawable {
            val density = itemView.resources.displayMetrics.density
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 6f * density
                setColor(relleno)
                setStroke((1.5f * density).toInt(), borde)
            }
        }
    }
}