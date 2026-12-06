# Plan de evaluación 4 y 5

Rama: `evaluacion-4-5`. La rama `main` conserva la versión anterior.
Las tareas siguientes son propuestas para registrar en Trello y asignarlas realmente; no representan actividades ya realizadas por cada estudiante.

| Tarjeta sugerida | Responsable sugerida | Evidencia esperada |
|---|---|---|
| Integración de inventario y conteo | Valentina | Probar flujo y documentar cambios |
| CRUD de catálogo y servicio de reportes | Constanza | Probar endpoints y persistencia |
| Integración OpenWeather y validación de formularios | Ambas | Capturas de consulta meteorológica y guardado |
| Pruebas JUnit y cobertura | Ambas | Informe real de cobertura y tests |
| APK firmado y README | Ambas | APK, huella del certificado y captura |
| Defensa técnica individual | Cada integrante | Practicar modificaciones sin apoyo |

## Guión de defensa individual (15 minutos)

1. Ejecutar los dos servicios y la aplicación. Mostrar modo REMOTO.
2. Explicar MVVM: View → StockScanViewModel → StockScanRepository → Retrofit → Spring Boot → H2. Room queda disponible como modo local separado.
3. Mostrar entidades, DTO, Repository, Service y Controller del backend.
4. Crear, editar y eliminar un producto sin stock desde Gestión. Explicar la versión de concurrencia.
5. Mostrar la tarjeta OpenWeather en el selector de tiendas y explicar que consulta el clima actual de Santiago sin modificar el inventario ni los microservicios propios. Explicar la configuración local de la clave API.
6. Ejecutar un conteo: las cantidades son temporales hasta confirmar; la confirmación guarda existencias y auditoría.
7. Ejecutar tests con JUnit y abrir el informe de cobertura.
8. Mostrar el APK firmado con la llave académica; explicar la configuración Gradle.
9. Mostrar aportes reales y tablero Trello; practicar una modificación de regla de stock o validación junto a su test.

## Antes de entregar

- [ ] Ejecutar app y ambos servicios sin errores.
- [ ] Confirmar GET/POST/PUT/DELETE y persistencia tras reinicio.
- [ ] Probar OpenWeather, manejo de clave ausente/inválida, errores de conexión y cámara.
- [ ] Ejecutar tests y comprobar al menos 80% de lógica, agregar más casos si falta.
- [ ] Generar APK firmado y verificar con apksigner; guardar capturas reales.
- [ ] Completar nombres oficiales, evidencias Trello y commits de ambos integrantes.
- [ ] Revisar plazo de entrega y detener cambios después de la fecha límite.
