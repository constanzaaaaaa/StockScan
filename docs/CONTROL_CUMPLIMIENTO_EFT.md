# StockScan — Control de cumplimiento DSY1105

**Base de auditoría:** revisión incremental del 5 de diciembre de 2026 sobre la rama `evaluacion-4-5`. Consultar el HEAD y GitHub Actions para identificar el último commit validado. Esta matriz es una guía de trabajo, no una certificación de cumplimiento ni una calificación.

## Fuentes oficiales entregadas

- Evaluación Parcial 4 — Encargo estudiante, páginas 2–6 (requisitos, forma de entrega, rúbrica).
- Evaluación Parcial 5 — Presentación estudiante, páginas 2–6 (defensa individual, rúbrica).
- EFT DSY1105 — Encargo docente, páginas 1–10 (indicadores, requisitos mínimos y forma de entrega), especialmente pp. 4–6.
- EFT DSY1105 — Presentación docente, páginas 1–13 (indicadores y defensa), especialmente pp. 6–9.
- Guías 1–4 de pruebas unitarias: JUnit/MockK/corrutinas, JaCoCo, Compose/Robolectric y JUnit puro.
- Evaluación anterior de Experiencia 2: conservar la funcionalidad, modularidad, validación, recursos nativos y diseño ya desarrollados.

## Evidencia técnica de referencia

- Rama: https://github.com/constanzaaaaaa/StockScan/tree/evaluacion-4-5
- Comparación: https://github.com/constanzaaaaaa/StockScan/compare/main...evaluacion-4-5
- CI del commit auditado: https://github.com/constanzaaaaaa/StockScan/actions/runs/47529324012
- Artefacto de CI: `stockscan-evaluacion` (ID 15936114865), con APK release de prueba e informes HTML/XML.
- CI exitoso en el commit auditado: ambos `mvn test`, `:app:testDebugUnitTest`, `:app:createDebugUnitTestCoverageReport` y `:app:assembleRelease`. 22 pruebas Android ejecutadas, 0 fallas, 0 omitidas. No incluye una prueba visual en emulador ni una validación integral en vivo de la API pública.
- Cobertura de líneas: total 375/2033 (18,45%); paquetes model 127/130 (97,69%), viewmodel 193/226 (85,40%), repository 46/138 (33,33%), remote 9/24 (37,50%). Conjunto de esas cuatro capas: 375/518 (72,39%); ramas 251/456 (55,04%). Medición explícita de esas capas, no de toda la aplicación; el profesor debe aceptar el alcance de lógica. Con el alcance fijo de cuatro paquetes se requieren por lo menos 40 líneas adicionales cubiertas para llegar al 80% de líneas (si no cambia el denominador).

## Matriz de requisitos y trabajo pendiente

| ID | Requisito y fuente | Estado | Evidencia / criterio de cierre |
|---|---|---|---|
| 01 | Contexto real o simulado (EFT p.4) | Implementado | Control de inventarios multitienda; mantener contexto y explicitar necesidad, usuarios y solución. |
| 02 | POO, herencia, polimorfismo (EFT IE1.3.1) | Implementado | StockScanViewModel : ViewModel, StockScanRepository e implementaciones local/remota. Demostrar uso de contrato y clases, no añadir herencia innecesaria. |
| 03 | MVVM y separación de paquetes (EFT IE2.3.1) | Implementado | model, repository, remote, data, viewmodel, navigation, ui. Mantener responsabilidades. |
| 04 | Material 3, personalización, jerarquía, adaptación (EFT pp.5,7 presentación) | Implementado, verificar visualmente | Theme.kt, componentes comunes, logo propio, desplazamientos. Ejecutar pantallas y comprobar tamaños. |
| 05 | Formularios internos, validación por campo, mensajes e iconos (EFT p.5) | Implementado en código, verificar | ValidacionCuenta, InventarioReglas, ValidacionTraslado y FormularioProductoModel; errores por campo en acceso, registro, recuperación, perfil, productos, movimientos, traslados, conteo, escaneo y reposiciones. |
| 06 | Navegación completa (EFT IE3.1.1) | Implementada en demo, verificar | NavHost registra login, registro, recuperación, perfil, tiendas e inventario; verificar navegación atrás, sesión vencida y cierre de sesión en dispositivo. |
| 07 | State/StateFlow, estado desacoplado (EFT p.5) | Implementado | MutableStateFlow privado, StateFlow público, collectAsStateWithLifecycle. Probar actualización, carga, error y guardado. |
| 08 | Animación y transiciones (EFT p.5) | Implementado en código, verificar | Splash animado, transiciones de entrada/salida y retorno en NavHost, AnimatedVisibility para mensajes y guardado. |
| 09 | Persistencia local Room (EFT IE2.3.1) | Implementado, verificar | AppDatabase, StockScanDAO, RoomStockScanRepository. Probar persistencia y CRUD en modo local tras reinicio. |
| 10 | Dos recursos nativos (EFT IE2.4.1) | Implementado, verificar | CameraX + ML Kit y Photo Picker con almacenamiento privado. Demostrar ambos, incluidos permisos y resultado visual. |
| 11 | Cuatro roles diferenciados (EFT p.5) | Implementado en demo | El servidor asigna OPERADOR al registro público y provisiona cuentas demo OPERADOR, BODEGA, GERENCIAL y TRASLADOS. Las escrituras de inventario se autorizan también en backend por rol; Gerencia solo cambia estado de tiendas en el snapshot y usa endpoints CRUD de catálogo. Los perfiles demo siguen usando credenciales compartidas para evaluación. |
| 12 | Inicio de sesión funcional (EFT p.5) | Implementado en demo | `POST /api/auth/login` acepta usuario o correo; PBKDF2 protege contraseñas y el backend emite token aleatorio. Las sesiones viven en memoria del proceso y no son autenticación de producción. |
| 13 | Registro de usuarios (EFT p.5) | Implementado en demo | Formulario Compose, validación en ViewModel y servidor, persistencia en H2, usuario/correo únicos y rol inicial OPERADOR. |
| 14 | Recuperación de contraseña (EFT p.5) | Implementado en demo, limitado | Código aleatorio de 6 dígitos, hash PBKDF2, expiración de 10 minutos, cambio real de contraseña y revocación de sesiones. No hay SMTP: la API entrega el código de demostración a la pantalla; no sirve como recuperación de producción. |
| 15 | Modificación de perfil (EFT p.5) | Implementado en demo | `Mi perfil` actualiza nombre/correo y permite cambiar contraseña con verificación de la actual; el backend conserva el rol y valida correo único. |
| 16 | Backend Spring Boot con base activa (P4/EFT) | Implementado en demo | Los dos microservicios usan Spring Boot/H2; ms-inventario incluye cuentas, hash de contraseña, roles y sesiones. Las sesiones se guardan en memoria y la recuperación no envía correo; no presentar como seguridad de producción. |
| 17 | CRUD remoto desde interfaz (P4/EFT) | Implementado, falta prueba integral | GET/POST/PUT/DELETE catálogo y PUT inventario con validación de permisos por rol. GET/POST reportes valida el token contra ms-inventario y solo permite GERENCIAL. Probar servicios vivos, reinicios, conflicto 409 y errores. |
| 18 | API externa pública Retrofit (P4/EFT) | Implementado en código, configurar clave y verificar | OpenWeather Current Weather se consulta desde TiendasView mediante Retrofit y muestra condición, temperatura, sensación térmica, humedad y viento de Santiago. La pauta cita OpenWeather como ejemplo de API pública (EFT Presentación, p.4). Requiere OPENWEATHER_API_KEY en local.properties, no incluida en Git. Probar respuesta real, actualización, clave inválida y pérdida de red. |
| 19 | Excepciones controladas y feedback (EFT presentación IE1.3.1) | Parcial | Manejo de IO y errores, rollback; mensajes generales. Verificar errores específicos HTTP, caída de servicio y no confirmar navegación prematuramente. |
| 20 | JUnit y aislamiento (P4/EFT y guías 1, 4) | En ampliación | Tests de ViewModel, AuthViewModel, AuthRepository, Retrofit/MockWebServer y nuevos tests instrumentados de Room. Confirmar resultados en el último CI; la compilación no sustituye pruebas manuales en dispositivo. |
| 21 | Cobertura mínima 80% (P4 p.3, EFT p.6; guía 2) | Falta | El último informe disponible antes de ampliar tests mostró 18% de líneas en el proyecto completo. No declarar 80% hasta descargar el informe JaCoCo del commit final, calcular el alcance acordado y comprobar líneas y ramas. No reducir el denominador excluyendo código sin justificación. |
| 22 | Pruebas de UI Compose (guía 3) | Parcial | Se agregaron pruebas instrumentadas de persistencia Room ejecutables en emulador; aún faltan pruebas de renderizado e interacción de pantallas Compose. No confundir pruebas de Room con pruebas de UI. |
| 23 | APK firmado y JKS (P4/EFT) | Parcial | APK CI compilado con llave aleatoria temporal; falta firma académica estable, verificación apksigner, instalación y evidencia. Entregar JKS de prueba al docente de forma privada conforme a instrucciones; jamás publicar contraseñas ni claves privadas. |
| 24 | README y documentación técnica (P4/EFT) | Parcial | README documenta arquitectura, cuentas demo, registro, recuperación, perfil, endpoints y pasos de aceptación. Completar nombres oficiales, evidencia de ejecución y firma académica estable. |
| 25 | GitHub público y aportes (P4/EFT IE2.3.2) | Parcial | Repositorio público, historial de ambas integrantes. Registrar contribuciones reales de ambas, sin crear autoría falsa. |
| 26 | Trello con distribución efectiva (P4/EFT) | No verificado | PLAN_EVALUACION_4_5.md solo propone tarjetas. Adjuntar tablero real, responsables, tareas y evidencias, no inventarlas. |
| 27 | Ejecutar en laboratorio / dispositivo (P5/EFT) | Pendiente de prueba | SDK 36, AGP 9.4.1, Gradle 9.6.0. CI usó Java 21 Android y Java 17 backend. El IDE del laboratorio antes admitía solo AGP 8.13.1; no asumir resuelto. Probar entorno compatible antes de evaluación. |
| 28 | Entregables AVA y defensa individual (P4/P5/EFT) | No verificado | Entrega grupal y formulario individual dentro de plazo. Cada integrante debe ejecutar, explicar y modificar sin IA durante la defensa. |

## Orden de trabajo (solo requisitos de las pautas)

- [x] A. Confirmar que el repositorio puede modificarse dentro del plazo de evaluación. No cambiar ramas entregadas después del límite.
- [x] B1. Incorporar el cuarto perfil de demostración **Encargado de traslados (ET-001)**, con permisos de traslado entre tiendas, validaciones de stock y registro doble en el historial existente.
- [x] B2. Implementar en modo demostración registro, login, recuperación y edición de perfil; el backend asigna roles y no permite autoelevar privilegios. Limitaciones pendientes: sesiones volátiles en memoria y código de recuperación mostrado por pantalla porque no existe proveedor de correo.
- [x] C. Incorporar validaciones por campo, iconos, mensajes y transiciones; esperar confirmación del guardado antes de navegar en producto, movimiento y conteo. Verificación visual y ejecución pendientes.
- [ ] D. Aumentar cobertura de Repository/ViewModel/Model/remote. Se añadieron casos de autenticación, validaciones y persistencia Room instrumentada; ejecutar CI, revisar JaCoCo y continuar hasta el 80% exigido. Añadir pruebas de interacción Compose según guía docente.
- [ ] E. Ejecutar app, ambos servicios y todos los flujos CRUD, persistencia local y remota, API externa, cámara y galería, incluyendo datos inválidos.
- [ ] F. Generar APK release con llave académica estable, verificar firma e instalar. Adjuntar evidencias y gestionar la llave según indicación docente.
- [ ] G. Actualizar README, evidencia de Trello y contribuciones reales; congelar versión y entregar en GitHub/AVA en plazo.
- [ ] H. Practicar defensa individual: explicación de excepciones y recursos nativos, prueba unitaria en vivo, formulario/componente nuevo y modificación funcional que impacte app y backend/base de datos. No usar IA durante la evaluación.

## Cambios realizados en esta revisión

- Se añadieron pruebas para AuthRepository, ramas de error y validación de AuthViewModel, permisos y conteos del StockScanViewModel, pruebas instrumentadas Room y renderizado Compose de login/registro. La ejecución debe comprobarse en el último GitHub Actions; no equivalen por sí solas a completar el requisito de 80%.
- El backend de inventario valida las diferencias del snapshot según el rol y exige correspondencia uno-a-uno entre movimientos y cambios de stock. El microservicio de reportes consulta la sesión activa en ms-inventario y restringe sus endpoints a GERENCIAL.
- El cuarto rol funcional de la demo es Encargado de traslados. No se implementó un rol adicional de Administrador de usuarios porque no está confirmado por la pauta.
- La revisión automatizada usa CI y un emulador para pruebas instrumentadas Room; aún no incluye inspección visual manual ni validación integral de cámara, galería y flujos de la app en un dispositivo real.
- En el commit de la funcionalidad de traslados se agregó el perfil ET-001, una pantalla de traslados, validación en ViewModel y pruebas unitarias para traslado válido, permisos, origen/destino, stock insuficiente y fallo de persistencia. El resultado de CI se debe comprobar antes de considerar esos tests aprobados.

- Revisión de interfaz: se añadieron reglas puras de validación y pruebas JUnit, iconos y mensajes por campo, transiciones Compose y confirmación de persistencia antes de navegar. No se ha medido la cobertura de estos cambios ni certificado su ejecución.

- Se añadieron pruebas unitarias de las reglas de campos y de reintento de OpenWeather, pruebas Compose de errores de acceso/registro y un control reproducible de cobertura de líneas de las cuatro capas lógicas (model, viewmodel, repository, remote) con umbral 80%. La medición nueva queda pendiente; no se declara porcentaje ni resultado aprobado.

- Reorganización de la suite local: 24 casos JUnit por funcionalidad, conservando aserciones de los 66 subescenarios anteriores y reinicializando fixtures cuando corresponde. Se conservan las pruebas instrumentadas y del backend. El informe anterior compartido por la estudiante mostró 664/824 líneas (80,58%) para model, viewmodel, repository y remote; la medición de la suite reorganizada debe repetirse. No se cambió el alcance de JaCoCo ni se excluyeron clases.
