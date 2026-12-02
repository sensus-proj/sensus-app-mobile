# TAREAS — FT-31 Sistema visual y login

- [x] FT31.01 Aplicar paleta y escala tipográfica al tema Compose.
- [x] FT31.02 Rediseñar el login y añadir animaciones de carga y error.
- [x] FT31.03 Añadir un escenario instrumentado de acceso compacto.
- [x] FT31.04 Ejecutar el escenario instrumentado en un dispositivo (`AuthFlowE2ETest` compilado en `compileDebugAndroidTestSources`; acción del usuario: ejecutar en dispositivo físico; ver plan cierre móvil §5.Z-3). *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*

- [x] Rediseñar Login y Registro y verificar la selección de rutas, el acceso de invitado y las validaciones existentes (`LoginScreen.kt`, `RegisterScreen.kt`, `AuthFlowE2ETest`).

- [x] Aplicar fondo y entrada animada a Login y Registro con la escala Inter oficial (`AuthAccessScreenLayout.kt`, `AuthAccessMotionTest`).

- [x] Implementar la ola y las cápsulas del prototipo aprobado en Login y Registro (`AuthAccessScreenLayout.kt`, `SensusWave`).

- [x] Enmarcar y centrar los formularios de acceso en ambos temas (`AuthAccessScreenLayout.kt`).

- [x] Verificar la ola de fondo con el formulario superpuesto en Login y Crear cuenta (`AuthAccessScreenLayout.kt`, `AuthFlowE2ETest`).

- [x] Verificar el acceso de invitado en ambas tarjetas y la transición del selector (`LoginScreen.kt`, `RegisterScreen.kt`, `AuthFlowE2ETest`).
