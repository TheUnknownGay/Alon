# Spécification de Sécurité Firestore — Alon (Phase 0 TDD)

1. Isolation des PII dans `/users/{userId}/private/account`.
2. Intégrité d'identité et `email_verified == true` exigé pour les écritures sociales.
3. Master Gate des conversations via `/conversations/{conversationId}/members/{uid}`.
4. Expiration stricte des stories à 24h (`expiresAt > request.time`).
5. Évaluations vérifiées uniquement après `status == 'completed'` et participation `accepted`.
6. Protection anti-spoofing, anti-shadow-fields et validation des IDs/tailles.
