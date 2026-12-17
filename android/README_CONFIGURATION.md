# Configuration et Compilation APK — Alon (Android Native, 100% Offre Gratuite)

## 1. Architecture sans service payant retenue
- **Cartographie** : **OpenStreetMap (`osmdroid` 6.1.20)** — 100% gratuit, aucune clé API Google Maps ni carte bancaire requise.
- **Authentification & Base de données** : **Firebase Authentication + Cloud Firestore** (projet `teak-will-7g33w`, base `ai-studio-3c8d5b26-9dbb-4ef5-ba1d-c7d3c4a0054c`) sur l'offre gratuite **Spark**.
- **Stockage local hors connexion** : **Room + DataStore + WorkManager** + cache persistant Firestore (100 Mo), avec nettoyage automatique des médias temporaires des stories.
- **Sécurité & Confidentialité** : `usesCleartextTraffic="false"`, sauvegardes/transferts de bases et préférences exclus (`allowBackup="false"`), validation stricte des URL HTTPS et des liens profonds FCM, Firebase App Check (Debug en développement / Play Integrity en Release), règles Firestore durcies.
- **Médias & Expiration 24h (hors Blaze)** : Les règles Firestore bloquent immédiatement toute lecture de story expirée dès `expiresAt <= request.time`, la politique TTL Firestore purge les documents expirés, et `MediaCacheManager` supprime les copies locales. (Firebase Cloud Storage et Cloud Functions restent optionnels et nécessitent le plan Blaze.)

## 2. Étapes externes requises avant la compilation de l'APK

1. **Enregistrer l'application Android dans Firebase Console (`teak-will-7g33w`)** :
   - Ajoutez l'application Android `re.alon.sorties` avec vos empreintes `SHA-1` et `SHA-256` (Debug et Release).
   - Téléchargez `google-services.json` et placez-le dans `android/app/google-services.json`.

2. **Activer les méthodes de connexion dans Firebase Authentication** :
   - Activez **Email/Password** et **Google** dans *Authentication > Sign-in method*.
   - Créez `android/local.properties` (non versionné) avec :
     ```properties
     ALON_FIRESTORE_DATABASE_ID=ai-studio-3c8d5b26-9dbb-4ef5-ba1d-c7d3c4a0054c
     ALON_GOOGLE_WEB_CLIENT_ID=167317717862-f7epe70sbt8fu9nq800ora4gvvdv72rd.apps.googleusercontent.com
     ```

3. **Déployer les index composites Firestore (obligatoire pour les requêtes multi-champs)** :
   - Les règles (`firestore.rules`) sont déjà déployées sur `ai-studio-3c8d5b26-9dbb-4ef5-ba1d-c7d3c4a0054c`.
   - Depuis la racine du dépôt, déployez `firestore.indexes.json` via Firebase CLI :
     ```bash
     firebase deploy --only firestore:indexes --project teak-will-7g33w
     ```

4. **Configurer Firebase App Check (recommandé avant diffusion APK)** :
   - En build Debug, relevez le jeton App Check affiché dans Logcat et enregistrez-le dans *App Check > Apps > Manage debug tokens*.
   - En build Release, activez le fournisseur **Play Integrity** dans *App Check*.

5. **Compilation automatique de l'APK sur GitHub Actions (recommandée)** :
   - Le workflow `.github/workflows/android-apk.yml` exécute automatiquement `testDebugUnitTest` puis `assembleDebug` à chaque `push` sur `main`/`master` (ou manuellement via *Actions > Build Alon Android APK > Run workflow*).
   - Pour inclure votre `google-services.json` sans le commiter dans Git, encodez-le en Base64 (`base64 -w 0 android/app/google-services.json` sous Linux/macOS ou `[Convert]::ToBase64String([IO.File]::ReadAllBytes("google-services.json"))` sous PowerShell) et ajoutez-le dans **Settings > Secrets and variables > Actions** sous le nom `GOOGLE_SERVICES_JSON_BASE64`.
   - Téléchargez ensuite l'artefact **`alon-debug-apk`** directement depuis la page d'exécution dans l'onglet **Actions** de GitHub.

6. **Compilation locale alternative (Android Studio / Gradle)** :
   - Si vous ouvrez aussi le dossier `android/` dans **Android Studio** :
     ```bash
     gradle testDebugUnitTest assembleDebug
     ```
   - L'APK installable est généré dans `android/app/build/outputs/apk/debug/app-debug.apk`.
