# Secure Hospice Management App

An Android application for a hospice in Leeds, built for COM6305 Secure Development and Deployment (Assessment 1). It lets authorised staff manage patients, appointments, visits and electronic care records while protecting sensitive health information.

**All data in this project is synthetic. No real patient or staff data is used at any stage.**

## Technology

- Kotlin and Jetpack Compose
- Room (local persistence)
- Android Keystore (encryption of sensitive fields, from Release 3)
- Firebase Authentication and Cloud Firestore (from Release 3)
- GitHub for version control and release tagging

## Security features

- Staff authentication with salted PBKDF2 password hashes and account lockout
- Role-based access control (Administrator, Doctor, Nurse, Healthcare Assistant, Receptionist)
- Input validation on every field and parameterised database queries
- Encryption of sensitive care-record fields using the Android Keystore
- No passwords, tokens or patient data written to logs
- Secrets such as google-services.json and keystores are excluded from the repository

## Releases

| Tag | Content |
|---|---|
| release-0 | Requirements, threat analysis and secure design (see docs/) |
| release-1 | Login, role-based access control, patient registration and validation |
| release-2 | Appointments and visits with clash detection |
| release-3 | Care records, field encryption and Firebase integration |
| release-4 | Audit trail, testing and fixes, signed release build |

## Running the app

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync, then run the app on an emulator running Android 8.0 (API 26) or later.
3. On first launch the app creates synthetic demo staff accounts, one for each role.
