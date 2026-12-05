# Firma académica

No publiques la llave privada (.jks) ni sus contraseñas en un repositorio público.
Genera una llave exclusiva para la evaluación en tu computador:

```powershell
keytool -genkeypair -storetype JKS -keystore firma/stockscan-academica.jks -alias stockscan -keyalg RSA -keysize 2048 -validity 3650
```

Usa la misma contraseña para el almacén y la llave (al menos seis caracteres).
Configura la variable de entorno `STOCKSCAN_SIGNING_PASSWORD` con esa contraseña en la terminal que ejecutará Gradle.
Luego ejecuta `.\gradlew.bat :app:assembleRelease`.
Si la llave ya existe no la reemplaces. Entrega la llave al docente por un canal privado autorizado y pregunta cómo cumplir la pauta sin divulgarla.
