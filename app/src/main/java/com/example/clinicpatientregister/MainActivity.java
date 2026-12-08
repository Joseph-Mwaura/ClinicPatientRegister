package com.example.clinicpatientregister;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    EditText etPatientId, etFullName, etAge, etPhone;
    RadioGroup rgGender;
    Spinner spWard;
    Switch swAdmitted;
    Button btnAdd, btnSearch, btnUpdate, btnDelete;
    RecyclerView rvPatients;

    FirebaseFirestore db;
    PatientAdapter adapter;
    ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        rgGender = findViewById(R.id.rgGender);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        spWard = findViewById(R.id.spWard);
        swAdmitted = findViewById(R.id.swAdmitted);

        btnAdd = findViewById(R.id.btnAdd);
        btnSearch = findViewById(R.id.btnSearch);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);

        rvPatients = findViewById(R.id.rvPatients);

        db = FirebaseFirestore.getInstance();

        ArrayAdapter<CharSequence> wardAdapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.ward_options,
                        android.R.layout.simple_spinner_item
                );

        wardAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spWard.setAdapter(wardAdapter);

        adapter = new PatientAdapter();
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        rvPatients.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> addPatient());
        btnSearch.setOnClickListener(v -> searchPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> confirmDelete());

        listenForPatients();
    }

    private String getPatientId() {
        return etPatientId.getText().toString().trim();
    }

    private String getGender() {
        int selectedId = rgGender.getCheckedRadioButtonId();

        if (selectedId == -1) return "";

        RadioButton selected = findViewById(selectedId);
        return selected.getText().toString();
    }

    private boolean validateForm() {
        String id = getPatientId();
        String name = etFullName.getText().toString().trim();
        String ageText = etAge.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (!id.matches("P[0-9]{4}")) {
            etPatientId.setError("Use format P0001");
            return false;
        }

        if (name.length() < 3) {
            etFullName.setError("Enter at least 3 characters");
            return false;
        }

        if (getGender().isEmpty()) {
            Toast.makeText(this, "Select gender", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (ageText.isEmpty()) {
            etAge.setError("Enter age");
            return false;
        }

        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            etAge.setError("Enter a valid age");
            return false;
        }

        if (age < 0 || age > 120) {
            etAge.setError("Age must be between 0 and 120");
            return false;
        }

        if (!phone.matches("(07|01)[0-9]{8}")) {
            etPhone.setError("Enter a valid 10-digit phone number");
            return false;
        }

        return true;
    }

    private Map<String, Object> getPatientData() {
        Map<String, Object> data = new HashMap<>();

        data.put("patientId", getPatientId());
        data.put("fullName", etFullName.getText().toString().trim());
        data.put("gender", getGender());
        data.put("age", Integer.parseInt(etAge.getText().toString().trim()));
        data.put("phone", etPhone.getText().toString().trim());
        data.put("ward", spWard.getSelectedItem().toString());
        data.put("admitted", swAdmitted.isChecked());

        return data;
    }

    private void addPatient() {
        if (!validateForm()) return;

        String id = getPatientId();

        db.collection("patients").document(id).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        Toast.makeText(this,
                                "Patient ID already exists!",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        db.collection("patients").document(id)
                                .set(getPatientData())
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(this,
                                                "Patient added successfully",
                                                Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        showError(e.getMessage()));
                    }
                })
                .addOnFailureListener(e -> showError(e.getMessage()));
    }

    private void searchPatient() {
        String id = getPatientId();

        if (id.isEmpty()) {
            etPatientId.setError("Enter patient ID");
            return;
        }

        db.collection("patients").document(id).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        Patient p = document.toObject(Patient.class);

                        if (p != null) {
                            etFullName.setText(p.getFullName());
                            etAge.setText(String.valueOf(p.getAge()));
                            etPhone.setText(p.getPhone());

                            if ("Female".equalsIgnoreCase(p.getGender())) {
                                rgGender.check(R.id.rbFemale);
                            } else {
                                rgGender.check(R.id.rbMale);
                            }

                            int position = ((ArrayAdapter) spWard.getAdapter())
                                    .getPosition(p.getWard());

                            spWard.setSelection(position);
                            swAdmitted.setChecked(p.isAdmitted());

                            Toast.makeText(this,
                                    "Patient found",
                                    Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this,
                                "Patient not found",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> showError(e.getMessage()));
    }

    private void updatePatient() {
        String id = getPatientId();
        String phone = etPhone.getText().toString().trim();

        if (id.isEmpty()) {
            etPatientId.setError("Enter patient ID");
            return;
        }

        if (!phone.matches("(07|01)[0-9]{8}")) {
            etPhone.setError("Enter a valid 10-digit phone number");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("phone", phone);
        updates.put("ward", spWard.getSelectedItem().toString());
        updates.put("admitted", swAdmitted.isChecked());

        db.collection("patients").document(id)
                .update(updates)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this,
                                "Patient updated successfully",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> showError(e.getMessage()));
    }

    private void confirmDelete() {
        String id = getPatientId();

        if (id.isEmpty()) {
            etPatientId.setError("Enter patient ID");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Patient")
                .setMessage("Are you sure you want to delete patient " + id + "?")
                .setPositiveButton("Delete", (dialog, which) -> deletePatient(id))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePatient(String id) {
        db.collection("patients").document(id)
                .delete()
                .addOnSuccessListener(unused ->
                        Toast.makeText(this,
                                "Patient deleted",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> showError(e.getMessage()));
    }

    private void listenForPatients() {
        listener = db.collection("patients")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }

                    if (snapshots != null) {
                        ArrayList<Patient> patients = new ArrayList<>();

                        for (DocumentSnapshot document : snapshots.getDocuments()) {
                            Patient p = document.toObject(Patient.class);

                            if (p != null) {
                                patients.add(p);
                            }
                        }

                        adapter.setPatients(patients);
                    }
                });
    }

    private void showError(String message) {
        Toast.makeText(this,
                "Error: " + message,
                Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (listener != null) {
            listener.remove();
        }
    }
}
