# TASKS — FT-04 Auth y Roles

> 1 PR = 1 slice. Orden: Model -> Repository -> UseCase -> ViewModel -> Screen -> Route -> DI -> Tests.
> Historias: SE-001, SE-002, SE-003, SE-004. **Pendientes, sin ejecutar.**

## Fase A — Dominio

- [x] T04.1 Crear `domain/auth/model/{Session,Role,User}.kt` — verif: `compileDebugKotlin`
- [x] T04.2 Crear `domain/auth/repository/AuthRepository.kt` — verif: `compileDebugKotlin`
- [x] T04.3 Crear `ValidatePasswordUseCase` con reglas puras — verif: `testDebugUnitTest`
- [x] T04.4 Crear `LoginUseCase` (formato de correo, 401 generico) — verif: `testDebugUnitTest`
- [x] T04.5 Crear `RegisterUseCase` (sin campos de documento) — verif: `testDebugUnitTest`
- [x] T04.6 Crear `SwitchRoleUseCase` — verif: `testDebugUnitTest`

## Fase B — Datos

- [x] T04.7 Crear `data/auth/dto/{LoginRequest,RegisterRequest,SessionDto}.kt` con `@SerialName` — verif: `compileDebugKotlin`
- [x] T04.8 Crear `data/auth/mapper/AuthMapper.kt` — verif: `testDebugUnitTest`
- [x] T04.9 Crear `data/auth/remote/AuthApi.kt` (`POST /api/auth/login`, `POST /api/auth/register`) — verif: `compileDebugKotlin`
- [x] T04.10 Crear `AuthRepositoryImpl` que persiste la sesion via `SessionManager` — verif: `testDebugUnitTest`
- [x] T04.11 Probar 401, timeout y error de red con `MockWebServer` — verif: `testDebugUnitTest`

## Fase C — Presentacion

- [x] T04.12 Crear `LoginViewState`, `LoginViewIntent`, `LoginViewEffect` — verif: `compileDebugKotlin`
- [x] T04.13 Crear `LoginViewModel` con `MviViewModel` — verif: `testDebugUnitTest`
- [x] T04.14 Migrar `LoginScreen` a `presentation/auth/login/` — verif: `compileDebugKotlin`
- [x] T04.15 Crear `RegisterViewState` con `role` y validacion por campo — verif: `compileDebugKotlin`
- [x] T04.16 Crear `RegisterViewModel` — verif: `testDebugUnitTest`
- [x] T04.17 Migrar `RegisterScreen` a `presentation/auth/register/` — verif: `compileDebugKotlin`
- [x] T04.18 Conectar `TermsScreen` al aviso de privacidad — verif: `compileDebugKotlin`

## Fase D — Navegacion y DI

- [x] T04.19 Registrar `Routes.Main(role)` y guardia de sesion en `SensusNavHost` — verif: `compileDebugKotlin`
- [x] T04.20 Binding `AuthRepository -> AuthRepositoryImpl` en `RepositoryModule` — verif: `compileDebugKotlin`
- [x] T04.21 Registrar use cases en DI — verif: `compileDebugKotlin`
- [x] T04.22 Implementar alternancia de rol sin reautenticar — verif: `testDebugUnitTest`

## Fase E — Pruebas y cierre

- [x] T04.23 Tests de `LoginScreen` y `RegisterScreen` con Compose Test Rule — verif: `compileDebugAndroidTestSources`
- [x] T04.24 Test de no enumeracion de usuarios — verif: `testDebugUnitTest`
- [x] T04.25 `compileDebugKotlin`, `testDebugUnitTest`, `lint` verdes — verif: Gradle
- [x] T04.26 `python scripts/check_layers.py` y `check_endpoints.py` PASS — verif: scripts
- [x] T04.27 Actualizar `docs/endpoints-internos.md` con los dos endpoints — verif: revision humana
- [x] T04.28 Actualizar `Memoria.md` §6 y `CHECKLIST_PR.md` — verif: revision humana
- [x] T04.29 Tag `v1.7.0-ft04` — verif: revision humana

## Fase F — Corrección de la contraseña en el registro (2026-12-01)

- [x] T04.30 Alinear el texto y la validación del registro con el servidor (RF-04-03), con pruebas de regresión — verif: `testDebugUnitTest`, `compileDebugAndroidTestSources`
- [x] T04.31 Iniciar sin marcar la aceptación de Términos y Privacidad (RF-04-09), con prueba de regresión — verif: `testDebugUnitTest`, `compileDebugAndroidTestSources`
- [x] T04.32 Volver al registro después de revisar los términos, sin guardar contraseñas ni registrar la aceptación antes de crear la cuenta (RF-04-10), con pruebas de regresión — verif: `testDebugUnitTest`, `compileDebugAndroidTestSources`
