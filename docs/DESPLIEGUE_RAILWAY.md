# StockScan en Railway · guía de despliegue

Esta configuración prepara ambos microservicios para nube, pero no acredita que ya estén publicados. No se requieren cambios a Room, navegación ni RetrofitService.

## Crear el proyecto
1. En Railway crea un proyecto y conecta dos servicios al repositorio constanzaaaaaa/StockScan, rama evaluacion-4-5 (no main). Usa nombres ms-inventario y ms-reportes.
2. En Settings → Source, configura Root Directory /backend/ms-inventario y /backend/ms-reportes, respectivamente. Cada directorio tiene Dockerfile. Configura la rama evaluacion-4-5 antes de desplegar.
3. Adjunta un volumen independiente a cada servicio con mount path /data. Mantén una réplica por servicio (H2 de archivo y sesiones en memoria). No uses un volumen compartido.
4. En cada servicio configura Healthcheck Path /health y genera un dominio público HTTPS. Railway inyecta PORT; el perfil cloud escucha en 0.0.0.0.
5. Variables de ms-inventario: STOCKSCAN_DEMO_PASSWORD (clave privada nueva, mínimo 12 caracteres), STOCKSCAN_DB_PASSWORD (secreto independiente recomendado). STOCKSCAN_ALLOW_REGISTRATION=false es el valor por defecto; habilitar temporalmente solo si se necesita demostrar el registro.
6. Variables de ms-reportes: STOCKSCAN_INVENTARIO_URL=https://DOMINIO_REAL_INVENTARIO (o referencia https://${{ms-inventario.RAILWAY_PUBLIC_DOMAIN}}) y STOCKSCAN_DB_PASSWORD (secreto independiente recomendado). Usar HTTPS para la comunicación con inventario.
7. Despliega ambos servicios y comprueba /health en los dos dominios. Comprueba GET /api/inventario y, con cuenta gerencial y token, GET /api/reportes y POST /api/reportes.

El entorno cloud utiliza datos ficticios nuevos en H2. No copiar bases locales con información personal. La clave demo se usa al crear las cuentas por primera vez; cambiar la variable no cambia contraseñas de cuentas que ya existen en el volumen. No borrar el volumen para rotar contraseñas. La recuperación local devuelve el código al cliente y por ello está desactivada en nube; el registro público también está desactivado por defecto. Las cuatro cuentas demo deben utilizarse solo en un entorno académico controlado, con contraseña privada. No es autenticación de producción. Las consultas de inventario sin autenticación contienen datos ficticios.

## Android en teléfono
La variante release usa por defecto los dominios públicos de Railway del proyecto académico. Para usar otro entorno HTTPS o ejecutar debug contra la nube, configurar ambas propiedades en local.properties de la raíz:
```properties
STOCKSCAN_INVENTARIO_URL=https://DOMINIO_REAL_INVENTARIO/
STOCKSCAN_REPORTES_URL=https://DOMINIO_REAL_REPORTES/
```
Mantener sdk.dir y OPENWEATHER_API_KEY existentes. No incluir la clave de OpenWeather en GitHub; una API key en BuildConfig se puede extraer del APK, por lo que para producción se debe usar un proxy backend y una clave restringida.
Sin las dos variables, debug conserva el emulador local (10.0.2.2) y release usa Railway. No usar URLs HTTP públicas. En release, verificar que el login muestra «Backend HTTPS en nube» antes de probar las cuentas.

Sincronizar Gradle y ejecutar en el celular, o generar un APK Release firmado con la misma JKS de entrega mediante Build → Generate Signed App Bundle or APK → APK → release. Para demostrar la nube, apagar los servicios locales, utilizar datos móviles y entrar con OP-007 o GE-001 y la contraseña privada del entorno Railway. Comprobar REMOTO · Spring Boot, consulta de stock, movimiento e historial; con GE-001, generar y consultar reportes. Adjuntar capturas del estado Railway y de la app. Si se utiliza un certificado distinto al APK instalado, Android puede requerir desinstalar la versión previa (se pierden los datos Room locales).

## Límites
H2 persiste en los volúmenes; las sesiones se invalidan al reiniciar el servicio. El almacenamiento Room permanece independiente. Railway puede aplicar cuotas/cargos según el plan; revisar antes de crear recursos. No declarar producción ni cumplimiento completo hasta validar el despliegue real.
