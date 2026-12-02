# TASKS — FT-44 Almacenamiento fail-closed y borrado local completo

## Fase A — Almacenamiento fail-closed

- [x] T44.1 Crear `data/local/VolatileSharedPreferences.kt` (solo memoria, editor transaccional, oyentes) — RF-FT44-01 — verif: `SessionWipeHardeningTest`.
- [x] T44.2 Sustituir en `SecurePreferences.buildPreferences` el respaldo en texto plano por `VolatileSharedPreferences` y borrar el archivo ilegible — RF-FT44-01, RNF-FT44-01.

## Fase B — Borrado local completo

- [x] T44.3 `SessionRepositoryImpl.localWipe` (`LocalSessionWipe` con `clearAllLocalTables` y `deletePushToken`, asignado en `SensusContainer`); borrado total con degradación segura — RF-FT44-02, RF-FT44-03.
- [x] T44.4 `deleteFirebasePushToken` con tiempo máximo de 3 s y cableado en `SensusContainer` — RF-FT44-03, RNF-FT44-02.
- [x] T44.5 `DeleteAccountUseCase` usa `clearLocalSession()` — RF-FT44-04 — verif: `Sprint1UseCasesTest`.

## Fase C — Verificación

- [x] T44.8 Generar `app/google-services.json` en CI (`ci.yml`, job `build`, opcional) y en el release (`release-playstore.yml`, obligatorio para publicar) desde el secreto `GOOGLE_SERVICES_JSON`, validando proyecto `sensus-dev-4f843` y paquete `sensus.com` sin imprimir el contenido — RF-FT44-03 — verif: validación `jq` local (archivo real `true`, archivo ajeno rechazado).
- [x] T44.6 Pruebas unitarias `SessionWipeHardeningTest` y regresión de las suites afectadas.
- [ ] T44.7 Verificación en dispositivo físico: cerrar sesión y comprobar con `adb` que `ai_messages`, `search_history` y `user_preferences` quedan vacías.
