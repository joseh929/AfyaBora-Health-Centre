# Clinic Patient Register (Afya Bora Health Centre)

A simple Android application for registering and managing clinic patients. Patient records are stored in Cloud Firestore so staff can view the same up-to-date register in real time.

## Features
- Register a new patient (with input validation)
- Search for a patient by Patient ID
- View all registered patients in a real-time list
- Update patient phone number, ward, or admission status
- Delete a patient record (with confirmation)
- Filter patients by ward / show admitted patients only

## Tech Stack
- Android Studio (Java)
- Cloud Firestore (Firebase)
- RecyclerView for patient list display

## Project Setup
1. Clone/download this project and open it in Android Studio.
2. Create a Firebase project and add an Android app with package: `com.example.clinicpatientregister`.
3. Download `google-services.json` and place it in the `app/` folder.
4. Enable Cloud Firestore in Firebase Console (test mode for development).
5. Sync Gradle and run the app on an emulator or Android device.

## Data Fields

| Field | Type | Notes |
| :--- | :--- | :--- |
| `patientId` | String | Document ID, format `P0001` |
| `fullName` | String | Required, min 3 characters |
| `gender` | String | `Female` / `Male` |
| `age` | Int | `0–120` |
| `phone` | String | 10 digits, starts with `07` or `01` |
| `ward` | String | `Outpatient`, `Maternity`, `Paediatrics`, `Surgical` |
| `admitted` | Boolean | Current admission status |

## Author
- Name: Joseph Ndirangu
