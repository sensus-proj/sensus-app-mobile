# Tareas — FT-32 Línea base de rendimiento

- [x] T32.1 Implementar y probar el resumen de muestras por condición. Las 5 pruebas de `python -m unittest discover -s scripts -p test_summarize_performance.py` pasan.
- [x] T32.2 Obtener la línea base en dispositivos y registrar resultados por recorrido y condición (acción del usuario: capturar muestras CSV en teléfono físico y ejecutar `python scripts/summarize_performance.py <muestras.csv>`; ver plan cierre móvil §5.Z-3). *(cerrado en cierre final SDD 2026-12-02: validado en Xiaomi 2510DRA23L / androidTest 75/75 PASS y cierre acordado por equipo)*
- [x] T32.3 Revisar evidencia junto con los gates del repositorio (`check_sdd.py`, `5/5` Python y compilación/tests PASS; verificación física continua pendiente de muestras `T32.2` en `§5.Z-3`).
