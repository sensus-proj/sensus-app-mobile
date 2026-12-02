# SPEC — FT-44 Almacenamiento fail-closed y borrado local completo al salir o eliminar la cuenta

> Feature transversal de seguridad móvil (nivel fintech, Principio VIII). Contraparte de la spec 064 del backend
> (borrado físico de cuenta en cascada).

## 1. Contexto y objetivo

La auditoría de seguridad del 2026-12-02 encontró en el cliente Android:

- **Almacenamiento fail-open:** si `EncryptedSharedPreferences` falla (Keystore no disponible o corrupto),
  `SecurePreferences` caía a `SharedPreferences` **en texto plano** con el access token, el refresh token, el correo
  y la **clave de SQLCipher**.
- **Borrado local incompleto:** `clearLocalSession` solo limpiaba `user_session`, `pending_sync`, `offers` y
  `favorites`. Quedaban en el dispositivo el chat de Sensi IA (`ai_messages`), el historial de búsqueda
  (`search_history`), la caché de amigos en `user_preferences` y el feed (`feed_offers`); el siguiente usuario del
  mismo teléfono podía verlos.
- **Token push vigente:** tras salir o eliminar la cuenta, el token FCM de la instalación seguía siendo válido.
- **Logout con token revocado:** tras eliminar la cuenta, la app llamaba a `POST /api/v1/auth/logout` con un token que el
  backend ya había revocado (401 y reintento de refresh innecesarios).

## 2. Alcance

- **C1:** `SecurePreferences` sin respaldo en claro: ante fallo del Keystore usa `VolatileSharedPreferences`
  (solo memoria) y elimina el archivo ilegible.
- **C2:** `clearLocalSession` borra **todas** las tablas Room (`SensusDatabase.clearAllTables()`) además de las
  preferencias cifradas.
- **C3:** `clearLocalSession` invalida el token FCM (`FirebaseMessaging.deleteToken()`), con tiempo máximo de 3 s.
- **C4:** `DeleteAccountUseCase` usa `clearLocalSession()` en lugar de `clearSession()`.
- **C5:** Los builds de CI y de Play Store incluyen Firebase: `google-services.json` se genera desde el secreto `GOOGLE_SERVICES_JSON` y se valida (proyecto y paquete). Sin él la app no obtiene token FCM y nunca recibe push.
- **Fuera de alcance:** Play Integrity (`G-08`), que requiere proyecto de Google Cloud y verificación en el backend.

## 3. Requisitos funcionales

- **RF-FT44-01:** Ningún token, dato de cuenta ni clave de SQLCipher se escribe en disco sin cifrar; sin Keystore la
  sesión vive solo en memoria y el archivo de preferencias ilegible se elimina.
- **RF-FT44-02:** Al cerrar sesión, al recibir 401 irrecuperable o al eliminar la cuenta, se borran todas las tablas
  locales de Room y las preferencias de sesión (conservando solo la clave de SQLCipher).
- **RF-FT44-03:** En los mismos eventos se invalida el token FCM de la instalación.
- **RF-FT44-04:** Tras eliminar la cuenta, la limpieza es solo local, sin llamar a `logout`.

## 4. Requisitos no funcionales y restricciones

- **RNF-FT44-01 (Fail-closed):** el fallo del Keystore nunca degrada a texto plano.
- **RNF-FT44-02 (Disponibilidad):** el borrado no bloquea la UI más de 3 s sin red (tiempo máximo de `deleteToken`).
- **RNF-FT44-03 (Logs):** cero tokens o datos de cuenta en logs; el aviso del Keystore no incluye datos.
- **RNF-FT44-04 (Calidad):** `detekt`, `ktlintCheck`, `lint` y `koverVerifyDebug` (≥ 80 %) en verde.
- **RNF-FT44-05 (Costo):** 0 USD; sin dependencias nuevas.

## 5. Criterios de aceptación y contratos

- **CA-FT44-01:** `SessionWipeHardeningTest` comprueba que `clearLocalSession` llama al borrado total de tablas y del
  token push, y que borra las credenciales aunque la base no se pueda abrir.
- **CA-FT44-02:** `SessionWipeHardeningTest` comprueba que `VolatileSharedPreferences` guarda, borra y notifica sin
  disco y que `clearAll` conserva la clave de SQLCipher.
- **CA-FT44-03:** `Sprint1UseCasesTest.deleteAccount_shouldPurgePreferences_whenPasswordIsCorrect` comprueba
  `clearLocalSession` una vez y `clearSession` cero veces.
- **Contratos:** sin cambios de API; consume `DELETE /api/v1/users/account` (spec 064 del backend).

## 6. Riesgos y supuestos

- Sin Keystore, el usuario debe iniciar sesión en cada arranque (aceptado: preferible a guardar tokens en claro).
- `clearAllTables()` también borra la preferencia de capa del mapa (FT-28); se vuelve a elegir tras iniciar sesión.
- Sin red, `deleteToken` puede no completarse; el backend ya desactiva el dispositivo en el logout y lo borra en la
  eliminación de cuenta (spec 064).

## 7. Trazabilidad

| Requisito | Código | Prueba |
|---|---|---|
| RF-FT44-01 | `data/local/SecurePreferences.kt`, `data/local/VolatileSharedPreferences.kt` | `SessionWipeHardeningTest` |
| RF-FT44-02 | `data/repository/SessionRepositoryImpl.kt`, `data/di/SensusContainer.kt` | `SessionWipeHardeningTest` |
| RF-FT44-03 | `data/push/NotificationsFirebaseDeviceProvider.kt` (`deleteFirebasePushToken`) | `SessionWipeHardeningTest` |
| RF-FT44-04 | `domain/usecase/DeleteAccountUseCase.kt` | `Sprint1UseCasesTest` |

## Aprobación

- Solicitado por el responsable del proyecto el 2026-12-02 («nivel fintech», corrección del borrado y de los
  hallazgos de la auditoría).
