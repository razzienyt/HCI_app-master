package com.example.hci_app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.hci_app.R

class DoctorDisplayAdapter(private var doctors: List<DoctorDisplayItem>) :
    RecyclerView.Adapter<DoctorDisplayAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDoctorName: TextView = view.findViewById(R.id.tvDoctorName)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val viewStatus: View = view.findViewById(R.id.viewStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_doctor_display, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val doctor = doctors[position]
        holder.tvDoctorName.text = doctor.name
        holder.tvStatus.text = doctor.status

        when (doctor.status) {
            "Available" -> {
                holder.viewStatus.setBackgroundResource(R.drawable.status_available)
                holder.tvStatus.setTextColor(holder.itemView.context.resources.getColor(R.color.green, holder.itemView.context.theme))
            }
            "On Break", "Busy" -> {
                holder.viewStatus.setBackgroundResource(R.drawable.status_busy)
                holder.tvStatus.setTextColor(holder.itemView.context.resources.getColor(R.color.red, holder.itemView.context.theme))
            }
            "Off Duty" -> {
                holder.viewStatus.setBackgroundResource(R.drawable.status_offduty)
                holder.tvStatus.setTextColor(holder.itemView.context.resources.getColor(R.color.gray, holder.itemView.context.theme))
            }
        }
    }

    override fun getItemCount() = doctors.size

    fun updateDoctors(newDoctors: List<DoctorDisplayItem>) {
        doctors = newDoctors
        notifyDataSetChanged()
    }
}

