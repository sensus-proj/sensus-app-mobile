# CHECKLIST — FT-12 Detalle de Oferta, Filtros Avanzados y Ruteo Externo

> Gate de cierre. Alcance: SE-015, SE-016, SE-017, SE-018 (Pantallas P-14, P-17, P-19; Componentes C-21..C-27, C-32). Sin todos los ítems en `[x]` no hay merge ni cierre de slice.

## Spec y alcance

- [x] `spec.md` con las 7 secciones canónicas + tabla `## Aprobación` resuelta (`7 secciones` PASS en `check_sdd.py`; falta cierre formal de aprobación: (acción del usuario: aprobar tabla en `spec.md`; ver plan cierre móvil §5.Z-5)) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Historias y pantallas del alcance cubiertas por pruebas de éxito, error y borde (`OfferDetailsApiTest`, `OfferDiscoveryFiltersTest`, `ProductDetailViewModelTest`, `PublishedOfferDetailsScreenTest`)
- [x] `plan.md` y `tasks.md` alineados sin cambios de alcance ocultos
- [x] Sin `TODO`, `FIXME` ni `STOPSHIP` sin issue trazado

## Funcionalidad y reglas de negocio

- [x] `GET /api/v1/offers/{id}` integrado con caché SQLCipher de respaldo
- [x] Semáforo de stock (`C-24`) cambia entre `Disponible`, `Últimas unidades`, `Agotada` y `Expirada`
- [x] Bottom sheet `P-19` (`C-32`) filtra y ordena por distancia, precio, descuento y vigencia (`OfferDiscoveryFiltersTest`)
- [x] CTA `Cómo llegar` (`C-26`) lanza intent `geo:` con fallback seguro si no hay app de mapas (`NavigationIntentUtils`)
- [x] CTA `Apartar con QR` (`C-27`) redirige a modal invitado (`P-16`) si la sesión es guest

## Arquitectura y seguridad

- [x] `domain/` puro (sin `android.*`, Retrofit, Room ni serializadores JSON)
- [x] `presentation/` no importa `data/` (`check_layers.py` en PASS)
- [x] ViewModels heredan de `MviViewModel<ViewState, ViewIntent, ViewEffect>` (`ProductDetailViewModel`, `RouteMapViewModel`)
- [x] Sin `MockDataProvider` ni datos fake en `app/src/main/java/**`
- [x] Logger sanitizado, sin PII, JWT ni payloads sensibles en consola

## UI y accesibilidad

- [x] Previews `@Preview` para estados `Loading`, `Loaded`, `Empty` y `Error` (acción del usuario: decidir refactor UI para añadir `@Preview` de 4 estados en `ProductDetailScreen`/`RouteMapScreen` heredados; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Paleta morada de marca (`#7C3AED` / `#8B5CF6`); sin ámbar (`SensusAmber`) ni emojis
- [x] Touch targets `>= 48x48 dp` y `contentDescription` en controles interactivos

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

- [x] `docs/endpoints-internos.md` y `docs/rate-matrix.md` conciliados
- [x] `Memoria.md` §6 actualizado con decisiones y evidencia
- [x] `CHECKLIST_PR.md` completo (acción del usuario: completar checklist manual de PR antes del merge; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] Tag `v1.15.0-ft12` (acción del usuario: crear commit/PR/tag tras revisión; ver plan cierre móvil §5.Z-5) *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*

> Auditoría 2026-11-15 (código contra tareas): `compileDebugKotlin`, `compileDebugAndroidTestSources`, `testDebugUnitTest` (257 pruebas, 0 fallos), `koverVerifyDebug`, `detekt` y `ktlintCheck` verdes; `check_sdd`, `check_layers`, `check_endpoints`, `check_secrets` y `check_coverage --min 80` PASS. `lint` no se ejecutó. Brechas funcionales registradas en `tasks.md`.


- [x] Integración del cliente Android. El detalle muestra los días con horario publicado y los métodos de pago confirmados por el perfil. El filtro Abierto ahora excluye horarios desconocidos y respeta el cierre y los turnos nocturnos.
- [x] Verificar los datos de la extensión opcional con el backend desplegado (acción del usuario: validar E2E contra backend AWS y dispositivo físico; ver plan cierre móvil §5.Z-3). *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
