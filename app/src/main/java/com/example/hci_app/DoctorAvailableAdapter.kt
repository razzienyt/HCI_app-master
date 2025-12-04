package com.example.hci_app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DoctorAvailableAdapter(
    private var doctors: List<DoctorAvailableItem>,
    private val onDoctorClick: (DoctorAvailableItem) -> Unit
) : RecyclerView.Adapter<DoctorAvailableAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDoctorName: TextView = view.findViewById(R.id.tvDoctorName)
        val tvSpecialty: TextView = view.findViewById(R.id.tvSpecialty)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_doctor_available, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val doctor = doctors[position]
        holder.tvDoctorName.text = doctor.name
        holder.tvSpecialty.text = doctor.specialty
        holder.tvStatus.text = doctor.status

        holder.itemView.setOnClickListener {
            onDoctorClick(doctor)
        }
    }

    override fun getItemCount() = doctors.size

    fun updateDoctors(newDoctors: List<DoctorAvailableItem>) {
        doctors = newDoctors
        notifyDataSetChanged()
    }
}

