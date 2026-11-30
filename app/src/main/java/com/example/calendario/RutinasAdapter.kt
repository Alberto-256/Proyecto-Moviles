package com.example.calendario

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RutinasAdapter(
    private val items: List<MisRutinasActivity.RutinaResumen>,
    private val onClick: (MisRutinasActivity.RutinaResumen) -> Unit
) : RecyclerView.Adapter<RutinasAdapter.RutinaViewHolder>() {

    class RutinaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val viewColor: View = itemView.findViewById(R.id.viewColorRutina)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreRutinaItem)
        val tvResumenHorario: TextView = itemView.findViewById(R.id.tvResumenHorarioRutina)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RutinaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rutina_boton, parent, false)
        return RutinaViewHolder(view)
    }

    override fun onBindViewHolder(holder: RutinaViewHolder, position: Int) {
        val item = items[position]
        holder.tvNombre.text = item.name
        holder.tvResumenHorario.text = item.scheduleSummary

        val parsed = runCatching { Color.parseColor(item.color) }
            .getOrElse { Color.parseColor("#137AAE") }
        val drawable = holder.viewColor.background as? GradientDrawable
        drawable?.setColor(parsed) ?: holder.viewColor.setBackgroundColor(parsed)

        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}