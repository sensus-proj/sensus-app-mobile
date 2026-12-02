# CHECKLIST — FT-44 Almacenamiento fail-closed y borrado local completo

## Spec, diseño y trazabilidad

- [x] `spec.md`, `plan.md` (con STRIDE) y `tasks.md` completos
- [x] Sin dependencias nuevas; costo USD $0

## Controles de seguridad

- [x] Sin respaldo en texto plano de tokens ni de la clave de SQLCipher (RF-FT44-01)
- [x] Borrado de todas las tablas Room al cerrar sesión o eliminar la cuenta (RF-FT44-02)
- [x] Invalidación del token FCM acotada a 3 s (RF-FT44-03)
- [x] Sin `logout` con token revocado tras la eliminación (RF-FT44-04)
- [x] Sin tokens ni datos de cuenta en logs (RNF-FT44-03)

## Calidad

- [x] Pruebas unitarias nuevas y de regresión en verde
- [x] `detekt`, `ktlintCheck`, `lint` y `koverVerifyDebug` en verde en local (CI pendiente del push)
- [ ] Verificación en dispositivo físico (T44.7)
