package com.example.optimus

import SousStructure
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class SousStructureAdapter(
    private val sousStructures: List<SousStructure>,
    private val onModifierClick: (SousStructure) -> Unit,
    private val onToggleStatusClick: (SousStructure) -> Unit
) : RecyclerView.Adapter<SousStructureAdapter.SousStructureViewHolder>() {

    class SousStructureViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgLogo: ImageView = itemView.findViewById(R.id.imgSousStructure)
        val tvNom: TextView = itemView.findViewById(R.id.tvNomSousStructure)
        val tvCategorie: TextView = itemView.findViewById(R.id.tvCategorieSousStructure)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatusSousStructure)
        val btnModifier: Button = itemView.findViewById(R.id.btnModifierSousStructure)
        val btnToggle: Button = itemView.findViewById(R.id.btnToggleStatusSousStructure)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SousStructureViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sous_structure, parent, false)
        return SousStructureViewHolder(view)
    }

    override fun onBindViewHolder(holder: SousStructureViewHolder, position: Int) {
        val ss = sousStructures[position]

        holder.tvNom.text = ss.nom
        holder.tvCategorie.text = ss.categorie
        holder.tvStatus.text = ss.status.replaceFirstChar { it.uppercase() }

        // Couleur du statut
        holder.tvStatus.setTextColor(
            if (ss.status.equals("ouvert", true)) 0xFF008000.toInt() else 0xFFFF0000.toInt()
        )

        // Bouton statut
        holder.btnToggle.text = if (ss.status.equals("ouvert", true)) "Fermer" else "Ouvrir"

        Glide.with(holder.itemView.context)
            .load(ss.logoUrl.takeIf { it.isNotEmpty() } ?: R.drawable.ckdo)
            .placeholder(R.drawable.ckdo)
            .error(R.drawable.ckdo)
            .into(holder.imgLogo)

        holder.btnModifier.setOnClickListener { onModifierClick(ss) }
        holder.btnToggle.setOnClickListener { onToggleStatusClick(ss) }
    }

    override fun getItemCount(): Int = sousStructures.size
}
