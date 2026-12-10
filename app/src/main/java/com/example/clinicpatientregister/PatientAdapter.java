package com.example.clinicpatientregister;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    private final List<Patient> patientList;
    private final OnPatientClickListener listener;

    public PatientAdapter(List<Patient> patientList, OnPatientClickListener listener) {
        this.patientList = patientList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient p = patientList.get(position);
        holder.tvId.setText(p.getPatientId());
        holder.tvName.setText(p.getFullName());
        holder.tvDetails.setText(p.getGender() + " | " + p.getAge() + " yrs | " + p.getPhone());
        String admittedText = p.isAdmitted() ? "Yes" : "No";
        holder.tvWard.setText("Ward: " + p.getWard() + " | Admitted: " + admittedText);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPatientClick(p);
            }
        });
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvId, tvName, tvDetails, tvWard;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvId = itemView.findViewById(R.id.tvItemId);
            tvName = itemView.findViewById(R.id.tvItemName);
            tvDetails = itemView.findViewById(R.id.tvItemDetails);
            tvWard = itemView.findViewById(R.id.tvItemWard);
        }
    }
}