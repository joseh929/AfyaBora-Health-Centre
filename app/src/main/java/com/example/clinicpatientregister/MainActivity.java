package com.example.clinicpatientregister;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;
import android.widget.AdapterView;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText etPatientId, etFullName, etAge, etPhone;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spWard, spFilterWard;
    private Switch swAdmitted, swAdmittedOnly;
    private Button btnAdd, btnSearch, btnUpdate, btnDelete, btnClear;
    private RecyclerView rvPatients;

    private FirebaseFirestore db;
    private PatientAdapter adapter;
    private final List<Patient> patientList = new ArrayList<>();
    private ListenerRegistration patientsListener;

    private static final String COLLECTION = "patients";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupWardSpinner();
        setupFilterSpinner();
        setupRecyclerView();
        setupButtons();

        // Real-time listener (also used by filters)
        listenToPatients();
    }

    private void bindViews() {
        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        spWard = findViewById(R.id.spWard);
        spFilterWard = findViewById(R.id.spFilterWard);
        swAdmitted = findViewById(R.id.swAdmitted);
        swAdmittedOnly = findViewById(R.id.swAdmittedOnly);
        btnAdd = findViewById(R.id.btnAdd);
        btnSearch = findViewById(R.id.btnSearch);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        btnClear = findViewById(R.id.btnClear);
        rvPatients = findViewById(R.id.rvPatients);
    }

    private void setupWardSpinner() {
        ArrayAdapter<CharSequence> wardAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.wards_array,
                android.R.layout.simple_spinner_item
        );
        wardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spWard.setAdapter(wardAdapter);
    }

    private void setupFilterSpinner() {
        ArrayAdapter<CharSequence> filterAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.wards_filter_array,
                android.R.layout.simple_spinner_item
        );
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilterWard.setAdapter(filterAdapter);

        // Re-query when filter changes
        spFilterWard.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                listenToPatients();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        swAdmittedOnly.setOnCheckedChangeListener((buttonView, isChecked) -> listenToPatients());
    }

    private void setupRecyclerView() {
        adapter = new PatientAdapter(patientList, patient -> {
            // Fill form when a list item is tapped
            fillForm(patient);
        });
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        rvPatients.setAdapter(adapter);
    }

    private void setupButtons() {
        btnAdd.setOnClickListener(v -> addPatient());
        btnSearch.setOnClickListener(v -> searchPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnClear.setOnClickListener(v -> clearForm());
    }

    // -------------------- VALIDATION --------------------

    private String getSelectedGender() {
        int selectedId = rgGender.getCheckedRadioButtonId();
        if (selectedId == R.id.rbFemale) return "Female";
        if (selectedId == R.id.rbMale) return "Male";
        return "";
    }

    private boolean validateInputs(boolean requireAll) {
        String id = etPatientId.getText().toString().trim();
        String name = etFullName.getText().toString().trim();
        String ageStr = etAge.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String gender = getSelectedGender();

        // Patient ID: P followed by 4 digits
        if (TextUtils.isEmpty(id)) {
            etPatientId.setError("Patient ID is required");
            etPatientId.requestFocus();
            return false;
        }
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("ID must be P followed by 4 digits (e.g. P0001)");
            etPatientId.requestFocus();
            return false;
        }

        if (requireAll) {
            // Full name: required, at least 3 characters
            if (TextUtils.isEmpty(name)) {
                etFullName.setError("Full name is required");
                etFullName.requestFocus();
                return false;
            }
            if (name.length() < 3) {
                etFullName.setError("Name must be at least 3 characters");
                etFullName.requestFocus();
                return false;
            }

            // Gender
            if (TextUtils.isEmpty(gender)) {
                Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
                return false;
            }

            // Age: 0 to 120
            if (TextUtils.isEmpty(ageStr)) {
                etAge.setError("Age is required");
                etAge.requestFocus();
                return false;
            }
            int age;
            try {
                age = Integer.parseInt(ageStr);
            } catch (NumberFormatException e) {
                etAge.setError("Age must be a number");
                etAge.requestFocus();
                return false;
            }
            if (age < 0 || age > 120) {
                etAge.setError("Age must be between 0 and 120");
                etAge.requestFocus();
                return false;
            }

            // Phone: 10 digits starting with 07 or 01
            if (TextUtils.isEmpty(phone)) {
                etPhone.setError("Phone number is required");
                etPhone.requestFocus();
                return false;
            }
            if (!phone.matches("^(07|01)\\d{8}$")) {
                etPhone.setError("Phone must be 10 digits starting with 07 or 01");
                etPhone.requestFocus();
                return false;
            }
        }

        return true;
    }

    private Patient buildPatientFromForm() {
        String id = etPatientId.getText().toString().trim();
        String name = etFullName.getText().toString().trim();
        String gender = getSelectedGender();
        int age = Integer.parseInt(etAge.getText().toString().trim());
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();
        return new Patient(id, name, gender, age, phone, ward, admitted);
    }

    // -------------------- CREATE --------------------

    private void addPatient() {
        if (!validateInputs(true)) return;

        String id = etPatientId.getText().toString().trim();
        Patient patient = buildPatientFromForm();

        // Do NOT overwrite an existing patient ID: check first
        db.collection(COLLECTION).document(id).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        etPatientId.setError("Patient ID already exists. Use a different ID.");
                        etPatientId.requestFocus();
                        Toast.makeText(this, "Duplicate ID: patient not added", Toast.LENGTH_SHORT).show();
                    } else {
                        db.collection(COLLECTION).document(id).set(patient)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Patient registered successfully", Toast.LENGTH_SHORT).show();
                                    clearForm();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error checking ID: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // -------------------- READ (SEARCH BY ID) --------------------

    private void searchPatient() {
        String id = etPatientId.getText().toString().trim();
        if (TextUtils.isEmpty(id)) {
            etPatientId.setError("Enter a Patient ID to search");
            etPatientId.requestFocus();
            return;
        }
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("ID must be P followed by 4 digits (e.g. P0001)");
            etPatientId.requestFocus();
            return;
        }

        db.collection(COLLECTION).document(id).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Patient patient = snapshot.toObject(Patient.class);
                        if (patient != null) {
                            fillForm(patient);
                            Toast.makeText(this, "Patient found", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "No patient found with ID " + id, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Search failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // -------------------- READ (REAL-TIME LIST) --------------------

    private void listenToPatients() {
        // Remove previous listener to avoid duplicates when filters change
        if (patientsListener != null) {
            patientsListener.remove();
        }

        Query query = db.collection(COLLECTION).orderBy("patientId", Query.Direction.ASCENDING);

        // Extension: filter by ward
        String selectedWard = spFilterWard.getSelectedItem() != null
                ? spFilterWard.getSelectedItem().toString() : "All wards";
        if (!"All wards".equals(selectedWard)) {
            query = db.collection(COLLECTION)
                    .whereEqualTo("ward", selectedWard)
                    .orderBy("patientId", Query.Direction.ASCENDING);
        }

        // Extension: show admitted only
        if (swAdmittedOnly.isChecked()) {
            if (!"All wards".equals(selectedWard)) {
                query = db.collection(COLLECTION)
                        .whereEqualTo("ward", selectedWard)
                        .whereEqualTo("admitted", true)
                        .orderBy("patientId", Query.Direction.ASCENDING);
            } else {
                query = db.collection(COLLECTION)
                        .whereEqualTo("admitted", true)
                        .orderBy("patientId", Query.Direction.ASCENDING);
            }
        }

        patientsListener = query.addSnapshotListener((value, error) -> {
            if (error != null) {
                Toast.makeText(this, "Listen failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            patientList.clear();
            if (value != null) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Patient p = doc.toObject(Patient.class);
                    if (p != null) {
                        patientList.add(p);
                    }
                }
            }
            adapter.notifyDataSetChanged();
        });
    }

    // -------------------- UPDATE --------------------

    private void updatePatient() {
        String id = etPatientId.getText().toString().trim();
        if (TextUtils.isEmpty(id) || !id.matches("^P\\d{4}$")) {
            etPatientId.setError("Enter a valid Patient ID (P0001)");
            etPatientId.requestFocus();
            return;
        }

        // Validate the fields being updated: phone, ward, admission status
        String phone = etPhone.getText().toString().trim();
        if (TextUtils.isEmpty(phone) || !phone.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("Phone must be 10 digits starting with 07 or 01");
            etPhone.requestFocus();
            return;
        }

        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        // Confirm the record exists, then update only the required fields
        db.collection(COLLECTION).document(id).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        Toast.makeText(this, "No patient found with ID " + id, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> updates = new HashMap<>();
                    updates.put("phone", phone);
                    updates.put("ward", ward);
                    updates.put("admitted", admitted);

                    db.collection(COLLECTION).document(id).update(updates)
                            .addOnSuccessListener(unused ->
                                    Toast.makeText(this, "Patient updated successfully", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // -------------------- DELETE --------------------

    private void confirmDelete() {
        String id = etPatientId.getText().toString().trim();
        if (TextUtils.isEmpty(id) || !id.matches("^P\\d{4}$")) {
            etPatientId.setError("Enter a valid Patient ID to delete");
            etPatientId.requestFocus();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirm Delete")
                .setMessage("Are you sure you want to delete patient " + id + "? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deletePatient(id))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePatient(String id) {
        db.collection(COLLECTION).document(id).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        Toast.makeText(this, "No patient found with ID " + id, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    db.collection(COLLECTION).document(id).delete()
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Patient deleted", Toast.LENGTH_SHORT).show();
                                clearForm();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // -------------------- HELPERS --------------------

    private void fillForm(Patient p) {
        etPatientId.setText(p.getPatientId());
        etFullName.setText(p.getFullName());
        etAge.setText(String.valueOf(p.getAge()));
        etPhone.setText(p.getPhone());
        swAdmitted.setChecked(p.isAdmitted());

        if ("Female".equalsIgnoreCase(p.getGender())) {
            rbFemale.setChecked(true);
        } else if ("Male".equalsIgnoreCase(p.getGender())) {
            rbMale.setChecked(true);
        } else {
            rgGender.clearCheck();
        }

        ArrayAdapter adapterWard = (ArrayAdapter) spWard.getAdapter();
        int pos = adapterWard.getPosition(p.getWard());
        if (pos >= 0) spWard.setSelection(pos);
    }

    private void clearForm() {
        etPatientId.setText("");
        etFullName.setText("");
        etAge.setText("");
        etPhone.setText("");
        rgGender.clearCheck();
        spWard.setSelection(0);
        swAdmitted.setChecked(false);
        etPatientId.setError(null);
        etFullName.setError(null);
        etAge.setError(null);
        etPhone.setError(null);
        etPatientId.requestFocus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (patientsListener != null) {
            patientsListener.remove();
        }
    }
}