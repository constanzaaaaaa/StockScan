# StockScan — Control de cumplimiento DSY1105

**Base de auditoría:** 5 de diciembre de 2026, rama `evaluacion-4-5`, commit `ca98c3ee884653c65977cf4dba063871f1343b4d`. Esta matriz es una guía de trabajo, no una certificación de cumplimiento ni una calificación.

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
| 05 | Formularios internos, validación por campo, mensajes e iconos (EFT p.5) | Parcial | FormularioProductoModel, InventarioReglas y LoginView; existen isError/supportingText, faltan iconos explícitos consistentes y formularios de usuario. |
| 06 | Navegación completa (EFT IE3.1.1) | Parcial | 15 rutas; faltan rutas de registro, recuperación y perfil. Verificar atrás, cierre de sesión, errores y permisos. |
| 07 | State/StateFlow, estado desacoplado (EFT p.5) | Implementado | MutableStateFlow privado, StateFlow público, collectAsStateWithLifecycle. Probar actualización, carga, error y guardado. |
| 08 | Animación y transiciones (EFT p.5) | Parcial / verificar | Splash animado y estado guardando. Revisar fluidez de navegación y retroalimentación real. |
| 09 | Persistencia local Room (EFT IE2.3.1) | Implementado, verificar | AppDatabase, StockScanDAO, RoomStockScanRepository. Probar persistencia y CRUD en modo local tras reinicio. |
| 10 | Dos recursos nativos (EFT IE2.4.1) | Implementado, verificar | CameraX + ML Kit y Photo Picker con almacenamiento privado. Demostrar ambos, incluidos permisos y resultado visual. |
| 11 | Cuatro roles diferenciados (EFT p.5) | Implementado en demo | Se agregó **Encargado de traslados (ET-001)**, con acceso exclusivo a una pantalla para mover productos entre dos tiendas habilitadas. La selección de perfil sigue siendo de demostración; no equivale a cuentas autenticadas. |
| 12 | Inicio de sesión funcional (EFT p.5) | Parcial | Login ficticio con contraseña compartida y selector de perfil. Integrar cuentas persistidas, autenticación y rol asignado; no permitir autoasignación de privilegios. |
| 13 | Registro de usuarios (EFT p.5) | Falta | Formulario, lógica de validación, persistencia y endpoint propio. Probar usuario duplicado e ingreso válido. |
| 14 | Recuperación de contraseña (EFT p.5) | Falta | Flujo seguro de recuperación, validación y persistencia. No simular éxito sin cambio real; no divulgar claves ni tokens. |
| 15 | Modificación de perfil (EFT p.5) | Falta | Pantalla para editar datos propios, validación y persistencia, sin cambios de privilegio por el usuario. |
| 16 | Backend Spring Boot con base activa (P4/EFT) | Implementado en parte | ms-inventario y ms-reportes, H2, controllers/services/repositories y tests verdes. Falta cubrir flujos obligatorios de usuarios y permisos. |
| 17 | CRUD remoto desde interfaz (P4/EFT) | Implementado, falta prueba integral | GET/POST/PUT/DELETE catálogo, PUT inventario y GET/POST reportes. Probar con servicios vivos, reinicios, conflicto 409 y respuesta al error. No requiere agregar CRUD artificial a reportes. |
| 18 | API externa pública Retrofit (P4/EFT) | Implementado, verificar | Open Food Facts en GestionProductoView; consulta sugerencias sin guardar automáticamente. Probar producto conocido 3017620422003, inexistente, pérdida de red. |
| 19 | Excepciones controladas y feedback (EFT presentación IE1.3.1) | Parcial | Manejo de IO y errores, rollback; mensajes generales. Verificar errores específicos HTTP, caída de servicio y no confirmar navegación prematuramente. |
| 20 | JUnit y aislamiento (P4/EFT y guías 1, 4) | Parcial | 22 tests Android verdes en el commit auditado, fakes y MockWebServer. Ampliar casos reales y probar nuevas cuentas. |
| 21 | Cobertura mínima 80% (P4 p.3, EFT p.6; guía 2) | Falta | 72,39% líneas de cuatro paquetes lógicos; 18,45% total del reporte. Añadir pruebas sin reducir artificialmente denominador; medir líneas y ramas. |
| 22 | Pruebas de UI Compose (guía 3) | Sin pruebas implementadas | No hay archivos de tests UI. Recomendación basada en guía: Robolectric/JUnit/Compose UI Test o AndroidX Test, validar renderizado y eventos; no es un requisito separado del 80% en la pauta. |
| 23 | APK firmado y JKS (P4/EFT) | Parcial | APK CI compilado con llave aleatoria temporal; falta firma académica estable, verificación apksigner, instalación y evidencia. Entregar JKS de prueba al docente de forma privada conforme a instrucciones; jamás publicar contraseñas ni claves privadas. |
| 24 | README y documentación técnica (P4/EFT) | Parcial | README incluye endpoints, instrucciones, contexto y limitaciones. Completar nombre oficial, árbol remoto, estado actual de CI, cuatro roles/usuarios, evidencia real de firma y pruebas. |
| 25 | GitHub público y aportes (P4/EFT IE2.3.2) | Parcial | Repositorio público, historial de ambas integrantes. Registrar contribuciones reales de ambas, sin crear autoría falsa. |
| 26 | Trello con distribución efectiva (P4/EFT) | No verificado | PLAN_EVALUACION_4_5.md solo propone tarjetas. Adjuntar tablero real, responsables, tareas y evidencias, no inventarlas. |
| 27 | Ejecutar en laboratorio / dispositivo (P5/EFT) | Pendiente de prueba | SDK 36, AGP 9.4.1, Gradle 9.6.0. CI usó Java 21 Android y Java 17 backend. El IDE del laboratorio antes admitía solo AGP 8.13.1; no asumir resuelto. Probar entorno compatible antes de evaluación. |
| 28 | Entregables AVA y defensa individual (P4/P5/EFT) | No verificado | Entrega grupal y formulario individual dentro de plazo. Cada integrante debe ejecutar, explicar y modificar sin IA durante la defensa. |

## Orden de trabajo (solo requisitos de las pautas)

- [ ] A. Confirmar que el repositorio puede modificarse dentro del plazo de evaluación. No cambiar ramas entregadas después del límite.
- [x] B1. Incorporar el cuarto perfil de demostración **Encargado de traslados (ET-001)**, con permisos de traslado entre tiendas, validaciones de stock y registro doble en el historial existente.
- [ ] B2. Completar registro de usuarios, autenticación, recuperación de contraseña y modificación de perfil exigidos por el EFT. El acceso actual sigue siendo una selección de perfiles ficticios.
- [ ] C. Validación por campo, iconos y mensajes de error; revisar navegación y la confirmación asíncrona de guardado.
- [ ] D. Aumentar cobertura de Repository/ViewModel/Model/remote. Ejecutar pruebas JUnit, pruebas de Room y errores, comprobar 80% de lógica y conservar informe completo. Añadir ejemplos de Compose según guía docente.
- [ ] E. Ejecutar app, ambos servicios y todos los flujos CRUD, persistencia local y remota, API externa, cámara y galería, incluyendo datos inválidos.
- [ ] F. Generar APK release con llave académica estable, verificar firma e instalar. Adjuntar evidencias y gestionar la llave según indicación docente.
- [ ] G. Actualizar README, evidencia de Trello y contribuciones reales; congelar versión y entregar en GitHub/AVA en plazo.
- [ ] H. Practicar defensa individual: explicación de excepciones y recursos nativos, prueba unitaria en vivo, formulario/componente nuevo y modificación funcional que impacte app y backend/base de datos. No usar IA durante la evaluación.

## Cambios realizados en esta revisión

- Se prepararon 10 tests JUnit complementarios para los flujos actuales de ViewModel y Repository. Se incorporan como código de prueba pendiente de validación automática; no se consideran aprobados hasta que GitHub Actions termine correctamente. No equivalen por sí solos a completar el requisito de 80%.
- El cuarto rol Administrador de usuarios es una propuesta, no una funcionalidad implementada ni aprobada.
- La revisión no incluye pruebas físicas en emulador/dispositivo ni ejecución propia de ambos servidores en este entorno.
- En el commit de la funcionalidad de traslados se agregó el perfil ET-001, una pantalla de traslados, validación en ViewModel y pruebas unitarias para traslado válido, permisos, origen/destino, stock insuficiente y fallo de persistencia. El resultado de CI se debe comprobar antes de considerar esos tests aprobados.
