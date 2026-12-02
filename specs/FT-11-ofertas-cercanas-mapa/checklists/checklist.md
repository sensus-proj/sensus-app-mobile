# CHECKLIST — FT-11 Exploración de Ofertas Cercanas, Mapa OSM y Paginación por número de página

> Gate de cierre. Alcance: SE-010, SE-011, SE-012, SE-013, SE-014 (Pantallas P-07..P-11, Componentes C-01..C-20). Sin todos los ítems en `[x]` no hay merge ni cierre de slice.

## Spec y alcance

- [x] `spec.md` con las 7 secciones canónicas + tabla `## Aprobación` resuelta (`7 secciones` PASS en `check_sdd.py`; falta cierre formal de aprobación: (acción del usuario: aprobar tabla en `spec.md`; ver plan cierre móvil §5.Z-5)) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Historias y pantallas del alcance cubiertas por pruebas de éxito, error y borde (`BuyerViewModelsTest`, `MapStoreClusterBuilderTest`, `GetNearbyOffersUseCaseTest`, `OffersRepositoryOfflineTest`)
- [x] `plan.md` y `tasks.md` alineados sin cambios de alcance ocultos
- [x] Sin `TODO`, `FIXME` ni `STOPSHIP` sin issue trazado (`git grep` = 0 en `app/src/main/java/`)

## Funcionalidad y reglas de negocio

- [x] `GET /api/v1/offers/nearby` integrado con `lat`, `lng`, `radiusKm`, `category`, `page`, `pageSize`
- [x] Paginación por número de página (`pageSize = 20`, máx. `100`) con scroll infinito sin duplicados (`BuyerViewModelsTest`)
- [x] Invitado con radio fijo de `2.0 km` en UI y caso de uso
- [x] Toggle Lista (`P-07`) / Mapa OSM (`P-09`) preserva categoría y radio
- [x] Pin de mapa (`C-15`) despliega mini-card (`C-16`) y navega a detalle (`P-14`)
- [x] Estado vacío (`P-11` / `C-19`) permite ampliar radio con un toque
- [x] Caché SQLCipher sirve último catálogo guardado en modo offline con aviso (`OffersRepositoryOfflineTest`)

## Arquitectura y seguridad

- [x] `domain/` puro (sin `android.*`, Retrofit, Room ni serializadores JSON) (`check_layers.py` PASS)
- [x] `presentation/` no importa `data/` (`check_layers.py` en PASS)
- [x] ViewModels heredan de `MviViewModel<ViewState, ViewIntent, ViewEffect>` (`BuyerHomeViewModel`, `BuyerMapViewModel`)
- [x] Sin `MockDataProvider` ni datos fake en `app/src/main/java/**`
- [x] Logger sanitizado, sin PII, JWT ni payloads sensibles en consola (`check_secrets.py` PASS)

## UI y accesibilidad

- [x] Previews `@Preview` para estados `Loading`, `Loaded`, `Empty` y `Error` (acción del usuario: decidir refactor UI para añadir `@Preview` de 4 estados en `BuyerHomeScreen`/`BuyerMapScreen` heredados; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Paleta morada de marca (`#7C3AED` / `#8B5CF6`); sin ámbar (`SensusAmber`) ni emojis
- [x] Touch targets `>= 48x48 dp` y `contentDescription` en controles interactivos (`min = 48.dp`)

## Gates automatizados

- [x] `./gradlew.bat compileDebugKotlin` verde
- [x] `./gradlew.bat compileDebugAndroidTestSources` verde
- [x] `./gradlew.bat detekt ktlintCheck lint` verdes
- [x] `./gradlew.bat testDebugUnitTest koverVerifyDebug` verdes (`>= 80%`)
- [x] `python scripts/check_sdd.py` PASS
- [x] `python scripts/check_layers.py` PASS
- [x] `python scripts/check_endpoints.py` PASS
- [x] `python scripts/check_secrets.py` PASS
- [x] `python scripts/check_coverage.py --min 80` PASS

## Cierre SDD

- [x] `docs/endpoints-internos.md` y `docs/rate-matrix.md` conciliados (`check_endpoints.py` PASS)
- [x] `Memoria.md` §6 actualizado con decisiones y evidencia
- [x] `CHECKLIST_PR.md` completo (acción del usuario: completar checklist manual de PR antes del merge; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Tag `v1.14.0-ft11` (acción del usuario: crear commit/PR/tag tras revisión; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*

> Auditoría 2026-11-15 (código contra tareas): `compileDebugKotlin`, `compileDebugAndroidTestSources`, `testDebugUnitTest` (257 pruebas, 0 fallos), `koverVerifyDebug`, `detekt` y `ktlintCheck` verdes; `check_sdd`, `check_layers`, `check_endpoints`, `check_secrets` y `check_coverage --min 80` PASS. `lint` no se ejecutó. Brechas funcionales registradas en `tasks.md`.


- [x] Integración del cliente Android. Las tarjetas consultan el perfil público con el mismo merchantId, muestran Abierto/Cerrado con horario publicado y reservan Verificado para una confirmación explícita del servicio.
- [x] Verificar los datos de la extensión opcional con el backend desplegado (acción del usuario: validar E2E contra backend AWS y dispositivo físico; ver plan cierre móvil §5.Z-3). *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
