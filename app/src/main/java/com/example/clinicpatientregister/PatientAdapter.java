package com.example.clinicpatientregister;

import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private final List<Patient> patients = new ArrayList<>();

    public void setPatients(List<Patient> newPatients) {
        patients.clear();
        patients.addAll(newPatients);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LinearLayout layout = new LinearLayout(parent.getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 12, 16, 12);

        TextView title = new TextView(parent.getContext());
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);

        TextView details = new TextView(parent.getContext());
        details.setTextSize(14);

        layout.addView(title);
        layout.addView(details);

        return new PatientViewHolder(layout, title, details);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient p = patients.get(position);

        holder.title.setText(p.getPatientId() + " - " + p.getFullName());

        holder.details.setText(
                "Gender: " + p.getGender()
                        + " | Age: " + p.getAge()
                        + "\nPhone: " + p.getPhone()
                        + "\nWard: " + p.getWard()
                        + " | Admitted: " + (p.isAdmitted() ? "Yes" : "No")
        );
    }

    @Override
    public int getItemCount() {
        return patients.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView title, details;

        PatientViewHolder(LinearLayout itemView, TextView title, TextView details) {
            super(itemView);
            this.title = title;
            this.details = details;
        }
    }
}
