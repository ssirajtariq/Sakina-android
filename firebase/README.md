# Sakina friend-connection backend (Firebase)

This enables **Friend connection** (PRD Stage 3 / FR-6–FR-8): pair by code, see friend's today's progress, and get a push when they pray.

## 1) Create Firebase project
1. Go to https://console.firebase.google.com and create a project.
2. Add an **Android app** with package name: `com.sakina.app` (and nickname Sakina).
3. Download `google-services.json` and place it at: `sakina-android/app/google-services.json`.
4. (The app builds without this file; friend features activate once it's present.)

## 2) Enable products
- **Authentication** -> Sign-in method -> enable **Anonymous**.
- **Firestore Database** -> create database (production mode is fine; rules below).
- **Cloud Messaging** -> enabled by default (needed for friend push notifications).

## 3) Deploy rules and the notification function
Install Firebase CLI (`npm i -g firebase-tools`) and log in:

```bash
cd sakina-android/firebase
firebase login
firebase use --add <YOUR_FIREBASE_PROJECT_ID>
firebase deploy --only firestore:rules
cd functions
npm install
npm run build
firebase deploy --only functions
```

> Cloud Functions require the **Blaze (pay-as-you-go)** plan. The usage for a small friend-pair app is expected to stay within free quotas; set a budget alert.

## 4) Build the app
Rebuild the APK after adding `google-services.json` (Android Studio: Build > Build APK(s), or the GitHub Actions workflow). Install the same APK on both phones.

## 5) Use it
- Both users open Sakina -> Friend tab.
- User A taps **Create my code** and shares the 6-character code.
- User B enters the code and taps **Join with code**.
- Both see each other's today's prayer progress. When one marks a prayer as done, the other gets a "X prayed Fajr" notification (requires the Cloud Function deployed).

## Data & privacy (per PRD)
- Only display name, today's prayer check-offs for connected users, and a push token are stored in Firestore.
- Location and full history stay on-device.
- Disconnect stops sharing. Firestore rules restrict access to the two pair members.