# PLAN — FT-44 Almacenamiento fail-closed y borrado local completo

## 1. Diseño por capa

- **Datos (`data/local/`):**
  - `VolatileSharedPreferences` (nuevo, `internal`): implementación de `SharedPreferences` en memoria
    (`ConcurrentHashMap`), con editor transaccional y oyentes. Nunca toca disco.
  - `SecurePreferences.buildPreferences`: si `MasterKey` o `EncryptedSharedPreferences` fallan, registra un aviso sin
    datos, elimina `sensus_secure_prefs` y devuelve `VolatileSharedPreferences`. La base SQLCipher, al no encontrar la
    clave, se recrea vacía (`DatabaseFactory`, E-02), lo que es correcto porque es solo caché.
- **Datos (`data/repository/SessionRepositoryImpl`):** nuevos parámetros opcionales `clearAllLocalTables` y
  `deletePushToken`. Si `clearAllLocalTables` existe, sustituye la limpieza parcial por DAO.
- **Datos (`data/push/`):** `deleteFirebasePushToken(context)` con `withTimeoutOrNull(3 s)` y sin registrar el token.
- **Composición (`data/di/SensusContainer`):** `clearAllLocalTables = { database.clearAllTables() }` y
  `deletePushToken = { deleteFirebasePushToken(context) }`.
- **Dominio (`domain/usecase/DeleteAccountUseCase`):** `clearLocalSession()` tras el éxito del backend.

## 2. Modelo de amenazas (STRIDE)

| Categoría | Amenaza | Mitigación |
|---|---|---|
| Information disclosure | Tokens y clave de SQLCipher en claro si falla el Keystore | `VolatileSharedPreferences` + borrado del archivo |
| Information disclosure | Chat de IA, búsquedas o amigos del usuario anterior visibles en el mismo teléfono | `clearAllTables()` en todo cierre |
| Spoofing / disclosure | Avisos push del usuario anterior en un dispositivo compartido | `deleteToken()` en todo cierre |
| Denial of service | Cierre bloqueado sin red | Tiempo máximo de 3 s |
| Tampering | Llamada `logout` con token revocado tras la baja | Limpieza solo local |

## 3. Pruebas

- Unitarias JVM: `SessionWipeHardeningTest` (4), `Sprint1UseCasesTest` (actualizada), regresión de
  `OffersRepositoryOfflineTest`, `SecurePreferencesClearAllTest` y `AccountDeletionViewModelTest`.
- Linters y cobertura: `detekt`, `ktlintCheck`, `lint`, `koverVerifyDebug`.

## 4. Costo

USD $0; sin dependencias nuevas.
