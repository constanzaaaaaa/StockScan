# StockScan · Grupo 6

**Proyecto Android Studio en Kotlin y Jetpack Compose**, basado en los ejemplos de clases y en la documentación del caso DSY1105.

> **Estado:** continuación para las evaluaciones 4 y 5. Android conserva MVVM y Room; se incorporan dos microservicios Spring Boot, Retrofit, consulta meteorológica externa OpenWeather y pruebas. Compilación y cobertura pendientes de validar en el entorno Android.

## Abrir y ejecutar

1. Clona el repositorio y abre la carpeta **StockScan** en Android Studio.
2. Deja que Gradle sincronice. Se requiere el SDK configurado por el proyecto y conexión para resolver dependencias AndroidX, Room, CameraX y ML Kit.
3. Ejecuta el módulo **app** en un teléfono Android con cámara o en un emulador.
4. Perfiles de prueba: `OP-007` (operador), `EB-001` (bodega), `GE-001` (gerencial) y `ET-001` (encargado de traslados); contraseña **`Demo-2026`** para los cuatro.
5. Elige una tienda (T-01 Norte, T-02 Centro o T-03 Sur). T-04 Reserva empieza deshabilitada.

## Estructura de carpetas y flujo

La carpeta principal del código está organizada por responsabilidad:

```text
com.example.stockscan/
├── MainActivity.kt
├── data/
│   ├── AppDatabase.kt
│   └── StockScanDAO.kt
├── model/
│   ├── StockScanModel.kt
│   ├── FormularioProductoModel.kt
│   └── InventarioReglas.kt
├── navigation/
│   ├── Destinos.kt
│   └── StockScanNavHost.kt
├── repository/
│   ├── StockScanRepository.kt
│   ├── RoomStockScanRepository.kt
│   └── FotoProductoRepository.kt
├── ui/
│   ├── components/
│   │   ├── ComponentesComunes.kt
│   │   └── CamaraCodigoBarras.kt
│   ├── screens/
│   │   ├── auth/
│   │   ├── home/
│   │   ├── inventory/
│   │   ├── products/
│   │   └── splash/
│   └── theme/
│       └── Theme.kt
└── viewmodel/
    ├── StockScanViewModel.kt
    └── StockScanViewModelFactory.kt
```

**Flujo principal:** `MainActivity` crea `AppDatabase`, `RoomStockScanRepository` y `StockScanViewModel`. Después llama a `StockScanNavHost`, que conecta `Destinos` con las pantallas. Las pantallas envían acciones al ViewModel; este aplica las reglas y utiliza `StockScanRepository` para persistir inventario con Room. El DAO queda interno a la implementación de Room.

**Fotografías:** `GestionProductoView` y `DetalleView` usan `FotoProductoRepository` para guardar y recuperar imágenes en el almacenamiento privado del dispositivo; esas imágenes no se guardan dentro de Room.

## Persistencia local

La aplicación utiliza **MVVM + Repository + Room**:

- `model/StockScanModel.kt`: estado de interfaz y modelos de inventario; las entidades Room están declaradas aquí y el conteo en curso es temporal.
- `data/AppDatabase.kt`: configura Room y los conversores. El nombre local de la base es `stockscan_database`.
- `data/StockScanDAO.kt`: adaptador interno requerido por Room; no se utiliza directamente desde ViewModel ni desde las pantallas.
- `repository/StockScanRepository.kt`: contrato de acceso a inventario.
- `repository/RoomStockScanRepository.kt`: implementación local que encapsula consultas y escrituras Room.
- `navigation/StockScanNavHost.kt` y `navigation/Destinos.kt`: registran las rutas y conectan cada pantalla.
- `ui/components/`: contiene componentes reutilizables y el lector de códigos.
- `ui/screens/`: agrupa pantallas por acceso, inicio, inventario, productos y splash.
- `viewmodel/StockScanViewModel.kt`: conserva el estado de interfaz y depende de Repository, no de Room ni del DAO.
- `viewmodel/StockScanViewModelFactory.kt`: inyección del repositorio al ViewModel.

Los datos de demostración se insertan una sola vez cuando la base de datos está vacía. Al cerrar y volver a abrir la aplicación, se recuperan tiendas, productos, existencias, movimientos y alertas. El conteo en curso no se restaura después de cerrar la app.

## Flujos de prueba recomendados

**Operador:**
- Accede con `OP-007` / `Demo-2026`, elige T-01 y consulta `2015`.
- Stock inicial P-001 en T-01: 8 u. Ejecuta **Entrada 12**; el resultado local es 20 u. y genera un movimiento.
- Inicia un conteo. Fija P-001=18, P-002=24, P-003=42. Revisa las diferencias, confirma y observa historial/alertas.
- El botón **Leer con la cámara** usa CameraX y ML Kit. Alternativa: introducir uno de los códigos de barras de prueba.

**Encargado de bodega:**
- Accede con `EB-001`; consulta stock y alertas de la tienda, declara reposición con motivo; esa acción no suma existencias. Puede resolver alertas manuales.

**Gerencial:**
- Accede con `GE-001`; revisa resumen por tiendas, administra estado de tienda, crea/edita catálogo y consulta historial.
- La pantalla **Reportes** presenta indicadores dentro de la aplicación; no crea ni descarga archivos.

**Encargado de traslados:**
- Accede con `ET-001`; abre **Traslados**, selecciona una tienda de origen, una tienda de destino, un producto y una cantidad.
- La aplicación valida que ambas tiendas estén habilitadas, que sean distintas y que exista stock suficiente en el origen.
- Al confirmar, descuenta unidades del origen, las suma al destino y registra dos movimientos vinculados por un identificador `TR-####`. El historial de traslados se consulta en la misma pantalla y también se puede buscar por identificador o motivo en Historial.
- El traslado se guarda como una única actualización del inventario mediante Repository: Room en modo local o el endpoint existente `PUT /api/inventario` cuando el servidor está disponible. No se agrega una tabla ni un endpoint nuevo.

## Validación visual y navegación

Los formularios muestran errores debajo del campo correspondiente e iconos de estado. Las reglas están en `ValidacionCuenta`, `ValidacionTraslado`, `InventarioReglas` y `FormularioProductoModel`; las pantallas Compose las consultan y los ViewModel verifican las operaciones. NavHost utiliza transiciones de entrada/salida y retorno; los mensajes y estados de guardado se animan. La navegación después de crear/editar/eliminar productos, movimientos y conteo espera la confirmación de persistencia.

## Alcance y limitaciones

- El servidor es la fuente de verdad cuando ambos modos están disponibles. Si no se puede conectar al inicio, la app usa el inventario local Room **independiente**, sin subir ni mezclar datos al servidor automáticamente.
- El servidor utiliza datos ficticios; credenciales de demostración, sin autenticación de producción. En ejecución local los servicios solo escuchan en localhost; el perfil cloud admite Railway con HTTPS. Consulta [la guía de despliegue](docs/DESPLIEGUE_RAILWAY.md).
- Las fotografías continúan en almacenamiento local; no se sincronizan.
- El conteo es temporal hasta que se confirma. El servidor guarda stock, movimientos y alertas conjuntamente; se usa una versión para rechazar escrituras obsoletas. El botón Actualizar inventario remoto recupera cambios de otras sesiones al instante sin interrumpir un conteo.
- OpenWeather muestra el clima actual de Santiago de Chile (condición, temperatura, sensación térmica, humedad y viento) en el selector de tiendas. Es informativa y no modifica inventario ni datos de los microservicios propios. Requiere una clave API configurada localmente; no se publica en GitHub.
- Los reportes remotos se guardan como históricos en una segunda base H2. No se exportan a Excel/CSV.
- La compilación, ejecución en emulador, cobertura del 80% y APK firmado deben verificarse antes de entregar.

## Datos de demostración

- T-01: 72 u. inicialmente, T-02: 126 u., T-03: 90 u. ⇒ 288 u. en total.
- T-04 no tiene stock y comienza deshabilitada.
- P-001 2015 · P-002 2016 · P-003 2017.
- Los cambios se conservan en Spring Boot cuando está conectado, o de forma independiente en Room en modo local.

## Evaluaciones 4 y 5 · Grupo 6

Integrantes: Valentina Lobos y Constanza (completar apellido y datos según registro oficial).

### Ejecutar los microservicios
Requisitos: JDK 17 completo, Maven 3.9+, Android Studio con el SDK/Gradle del proyecto.

#### Iniciar todo el backend en Windows

Desde la carpeta raíz del proyecto, ejecuta una sola vez:

```powershell
.\\backend\\iniciar-backend.bat
```

El script abre dos ventanas de terminal y levanta automáticamente ambos microservicios: inventario (puerto 8081) y reportes (puerto 8082). Mantén las dos ventanas abiertas mientras uses StockScan. Para detenerlos, cierra cada ventana o pulsa Ctrl+C en ambas. Requiere JDK 17 y Maven instalados y disponibles en PATH.

Si prefieres iniciarlos manualmente, abre dos terminales y ejecuta `mvn spring-boot:run` desde `backend/ms-inventario` y `backend/ms-reportes`, respectivamente.

El microservicio `ms-reportes` valida el token consultando `GET /api/auth/profile` en `ms-inventario`: una sesión ausente o revocada recibe 401 y los perfiles distintos de `GERENCIAL` reciben 403. La interfaz oculta Reportes a otros perfiles, pero la autorización también se aplica en el servidor.

El primero inicia en el puerto 8081 y el segundo en 8082. Ambos tienen H2 persistente en su carpeta `data/`. Las bases se crean al iniciar; inventario se inicializa con el catálogo original una sola vez.

Abre Android Studio, sincroniza y ejecuta en emulador. La rama de evaluación usa SDK 36 y versiones compatibles de Core, Navigation, Activity y Lifecycle porque SDK 37 no estaba disponible en GitHub Actions. La rama main mantiene su configuración original. Retrofit usa `10.0.2.2` (host del emulador). La cabecera de la app muestra REMOTO o LOCAL. Para un teléfono físico por USB, usa `adb reverse tcp:8081 tcp:8081` y `adb reverse tcp:8082 tcp:8082`, y compila con `-PstockscanHost=127.0.0.1`.

### Endpoints

| Método | Endpoint | Servicio | Uso |
|---|---|---|---|
| GET | /api/inventario | 8081 | Cargar inventario y versión |
| PUT | /api/inventario | 8081 | Guardar movimientos, existencias, tiendas y alertas atómicamente |
| GET | /api/productos | 8081 | Consultar catálogo (la app también recibe catálogo en GET inventario) |
| POST | /api/productos | 8081 | Crear producto |
| PUT | /api/productos/{id} | 8081 | Editar producto |
| DELETE | /api/productos/{id}?version=N | 8081 | Eliminar sin stock ni historial |
| GET | /api/reportes | 8082 | Recuperar reportes históricos (solo GERENCIAL; requiere token Bearer) |
| POST | /api/reportes | 8082 | Generar y guardar reporte desde inventario remoto (solo GERENCIAL; requiere token Bearer) |
| POST | /api/auth/register | 8081 | Registrar cuenta nueva como OPERADOR |
| POST | /api/auth/login | 8081 | Iniciar sesión con usuario/correo y contraseña |
| POST | /api/auth/recovery/request | 8081 | Solicitar código temporal de recuperación |
| POST | /api/auth/recovery/reset | 8081 | Restablecer contraseña y revocar sesiones |
| GET | /api/auth/profile | 8081 | Consultar perfil de la sesión |
| PUT | /api/auth/profile | 8081 | Actualizar nombre/correo o contraseña propia |
| POST | /api/auth/logout | 8081 | Cerrar sesión y revocar token |
| GET | https://api.openweathermap.org/data/2.5/weather?lat=-33.4489&lon=-70.6693&appid={API_KEY}&units=metric&lang=es | OpenWeather | Mostrar clima actual de Santiago de Chile en el selector de tiendas |

Documentación de API externa: https://openweathermap.org/api/current

### Configurar OpenWeather

1. Crea una cuenta gratuita en [OpenWeather](https://home.openweathermap.org/users/sign_up) y genera una API key desde tu panel.
2. En Android Studio abre el archivo `local.properties` que ya existe en la raíz del proyecto. **No borres la línea `sdk.dir`**.
3. Agrega al final, reemplazando el texto de ejemplo por tu clave real:

```properties
OPENWEATHER_API_KEY=PEGA_AQUI_TU_CLAVE
```

4. Sincroniza Gradle y vuelve a ejecutar la app. La clave se lee desde `local.properties` y ese archivo está excluido de Git por `.gitignore`; nunca la subas al repositorio.
5. Si acabas de crear la clave y devuelve 401, espera a que OpenWeather la active y vuelve a intentar.

La clave queda incorporada en el APK de demostración al compilar. No es una protección para una app de producción; para distribución pública habría que consultar OpenWeather desde un backend propio y mantener la clave solo en el servidor.

### Pruebas de aceptación

1. Iniciar ambos servicios y confirmar etiqueta REMOTO.
2. En el acceso, crear una cuenta nueva con nombre, usuario, correo y contraseña. Confirmar que el servidor le asigna OPERADOR; intentar duplicar el usuario/correo y comprobar el rechazo.
3. Iniciar sesión con usuario o correo. En **Mi perfil**, modificar nombre/correo y verificar que el rol no se puede editar. Cambiar contraseña solo ingresando la clave actual.
4. Solicitar recuperación para una cuenta de demostración, usar el código temporal que la API devuelve en este entorno académico y restablecer la contraseña. Confirmar que el token anterior deja de servir y que la clave nueva permite iniciar sesión. La demo no envía correo; el código se entrega explícitamente en pantalla.
5. Entrar como gerencia GE-001, crear producto sin stock, editarlo y eliminarlo. Reiniciar la app y ver persistencia.
6. En el selector de tiendas, comprobar que OpenWeather muestre la condición actual, temperatura, sensación térmica, humedad y viento de Santiago. Probar también la opción de actualizar y el manejo de clave ausente, clave inválida y pérdida de conexión.
7. Entrar como operador OP-007, seleccionar T-01 y P-001, registrar una entrada de 12: de 8 a 20 en base recién inicializada.
8. Iniciar conteo; registrar cantidades y revisar diferencias. Antes de confirmar el stock no cambia; confirmar y verificar en historial y servidor.
9. Como bodega EB-001, declarar reposición y resolver alerta; no aumenta stock.
10. Como gerencia, ir a Reportes, generar reporte y recuperar historial.
11. Como encargado de traslados ET-001, anotar el stock actual de P-001 en T-01 y T-02, mover 3 unidades desde T-01 a T-02 y comprobar que el origen disminuya en 3 y el destino aumente en 3. El historial debe mostrar la salida y la recepción con el mismo identificador TR.
12. Reiniciar el servidor y la app; comprobar datos guardados. Probar rechazo de modificación obsoleta y modo local independiente.

### Tests y cobertura

La suite Android local contiene **24 funciones JUnit `@Test`**: casos agrupados por funcionalidad (cuentas, formularios, modelo, ViewModel, traslados, persistencia e integraciones). Se conservan los subescenarios y sus aserciones originales; los casos con dependencias simuladas se reinicializan entre subescenarios. Los 6 tests instrumentados de Room/Compose y los 18 casos del backend son independientes y no se incluyen en los 24.

La organización sigue las guías docentes de JUnit, aislamiento de dependencias, control de corrutinas y JaCoCo. Los repositorios simulados se implementan con fakes y MockWebServer en lugar de añadir MockK. Los tests UI existentes se ejecutan instrumentados, no con Robolectric. Una agrupación reduce los resultados individuales de JUnit, no la cantidad de reglas verificadas; si un subescenario falla, el resto de su grupo no se ejecuta.

Para repetir sin reutilizar resultados en Windows:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport --rerun-tasks
```

No se modifica el denominador de cobertura ni las clases de producción. El resultado de cobertura debe verificarse después de la reorganización.


En Windows, desde la raíz:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport
```

En Linux/macOS:

```bash
./gradlew :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport
```

Para ejecutar las pruebas instrumentadas de Room en un emulador iniciado:

```bash
./gradlew connectedDebugAndroidTest
```

Abrir el informe de cobertura generado en `app/build/reports/` y comprobar el porcentaje del código lógico. El control automático usa las cuatro capas completas `model`, `viewmodel`, `repository` y `remote`, sin excluir clases individuales. Ejecutar con Python 3:

```bash
python3 scripts/cobertura_logica.py app/build/reports
```

Si hay varios XML compatibles, indicar directamente el XML de JaCoCo de la prueba unitaria debug. GitHub Actions ejecuta este control y señala el incumplimiento del 80%; el informe sigue siendo necesario para acreditar el requisito. El alcance de capas lógicas debe concordar con la interpretación docente. Las pruebas incluyen reglas de stock, formularios, conteo, permisos, alertas, CRUD, rechazo de guardado y Retrofit con MockWebServer. No se declara un 80% sin ejecutar y medir.

Backend: ejecutar `mvn test` dentro de cada servicio.

### Firma académica y APK

Genera una **llave exclusiva de demostración académica** siguiendo [firma/README.md](firma/README.md). La configuración de Gradle lee la contraseña desde `STOCKSCAN_SIGNING_PASSWORD`; no se sube la llave privada ni su contraseña al repositorio público. El docente puede recibir la llave por un canal privado autorizado.

```powershell
.\gradlew.bat :app:assembleRelease
```

APK esperado: `app/build/outputs/apk/release/app-release.apk`. Comprobar con `apksigner verify --verbose --print-certs app-release.apk` y guardar evidencia real del APK y certificado. El APK, la comprobación de firma y las capturas quedan pendientes de la compilación. El flujo de CI genera una llave temporal descartable solo para comprobar el build; no equivale a la llave de entrega.

### Colaboración y defensa

Ver [PLAN_EVALUACION_4_5.md](PLAN_EVALUACION_4_5.md) para tareas sugeridas y guión de defensa. Registrar actividad real de cada integrante en GitHub y Trello; no se inventan commits ni evidencias.
