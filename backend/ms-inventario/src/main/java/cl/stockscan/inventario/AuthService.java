package cl.stockscan.inventario;

import cl.stockscan.inventario.AuthDto.*;
import jakarta.transaction.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Autenticación de demostración para el EFT.
 * Las contraseñas se derivan con PBKDF2; las sesiones usan tokens aleatorios
 * de corta duración. El rol se asigna en el servidor y no se acepta en registro
 * ni en modificación de perfil.
 */
@Service
public class AuthService {
    private static final int ITERACIONES = 120_000;
    private static final int DURACION_SESION_SEGUNDOS = 43_200;
    private static final int DURACION_CODIGO_SEGUNDOS = 600;

    @Value("${stockscan.demo.password:Demo-2026}")
    private String claveDemo = "Demo-2026";
    @Value("${stockscan.demo.recovery-enabled:true}")
    private boolean recuperacionDemoHabilitada = true;
    @Value("${stockscan.demo.registration-enabled:true}")
    private boolean registroDemoHabilitado = true;

    private final UsuarioRepository usuarios;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();

    private record Sesion(String usuarioId, long expiraEpoch) {}

    public AuthService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /** Crea las cuatro cuentas ficticias solo si aún no existen; nunca sobrescribe claves cambiadas. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void inicializarCuentasDemo() {
        if (!recuperacionDemoHabilitada && (claveDemo.length() < 12 || "Demo-2026".equals(claveDemo))) {
            throw new IllegalStateException("Configura una clave de demostración privada de al menos 12 caracteres");
        }
        crearDemoSiFalta("OP-007", "op-007@stockscan.demo", "Operador de prueba", "OPERADOR");
        crearDemoSiFalta("EB-001", "eb-001@stockscan.demo", "Encargado de bodega", "BODEGA");
        crearDemoSiFalta("GE-001", "ge-001@stockscan.demo", "Gerencia de prueba", "GERENCIAL");
        crearDemoSiFalta("ET-001", "et-001@stockscan.demo", "Encargado de traslados", "TRASLADOS");
    }

    private void crearDemoSiFalta(String username, String email, String nombre, String rol) {
        if (usuarios.findByUsernameIgnoreCase(username).isEmpty()) {
            usuarios.save(new UsuarioEntity("USR-" + UUID.randomUUID(), username, email, nombre,
                    derivarClave(claveDemo), rol));
        }
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest solicitud) {
        if (!registroDemoHabilitado) error(HttpStatus.FORBIDDEN, "Registro público deshabilitado en esta demo");
        if (solicitud == null) error(HttpStatus.BAD_REQUEST, "Completa los datos de registro");
        String nombre = limpiar(solicitud.nombre());
        String username = limpiar(solicitud.username());
        String email = limpiar(solicitud.email()).toLowerCase();
        validarNombre(nombre);
        if (!username.matches("[A-Za-z0-9._-]{4,24}")) {
            error(HttpStatus.BAD_REQUEST, "El usuario debe tener entre 4 y 24 caracteres (letras, números, punto, guion o guion bajo)");
        }
        validarEmail(email);
        validarClave(solicitud.password());
        if (usuarios.existsByUsernameIgnoreCase(username)) error(HttpStatus.CONFLICT, "Ese nombre de usuario ya existe");
        if (usuarios.existsByEmailIgnoreCase(email)) error(HttpStatus.CONFLICT, "Ese correo ya está registrado");

        // Los registros públicos siempre comienzan como operador; no se puede autoasignar privilegios.
        UsuarioEntity nuevo = new UsuarioEntity("USR-" + UUID.randomUUID(), username, email, nombre,
                derivarClave(solicitud.password()), "OPERADOR");
        return emitir(usuarios.save(nuevo));
    }

    @Transactional
    public AuthResponse ingresar(LoginRequest solicitud) {
        if (solicitud == null || vacio(solicitud.identificador()) || vacio(solicitud.password())) {
            error(HttpStatus.BAD_REQUEST, "Ingresa usuario/correo y contraseña");
        }
        String identificador = solicitud.identificador().trim();
        UsuarioEntity usuario = usuarios.findByUsernameIgnoreCase(identificador)
                .or(() -> usuarios.findByEmailIgnoreCase(identificador))
                .orElseThrow(() -> respuesta(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas"));
        if (!verificarClave(solicitud.password(), usuario.getClaveHash())) {
            error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
        }
        return emitir(usuario);
    }

    @Transactional
    public RecuperacionResponse solicitarRecuperacion(RecuperacionRequest solicitud) {
        if (!recuperacionDemoHabilitada) error(HttpStatus.FORBIDDEN, "Recuperación de demostración deshabilitada en nube");
        if (solicitud == null || vacio(solicitud.identificador())) {
            error(HttpStatus.BAD_REQUEST, "Ingresa tu usuario o correo");
        }
        String identificador = solicitud.identificador().trim();
        UsuarioEntity usuario = usuarios.findByUsernameIgnoreCase(identificador)
                .or(() -> usuarios.findByEmailIgnoreCase(identificador))
                .orElse(null);
        if (usuario == null) {
            // Respuesta indistinguible para no confirmar si una cuenta existe.
            return new RecuperacionResponse("Si la cuenta existe, se generó un código de recuperación.", null, DURACION_CODIGO_SEGUNDOS);
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        usuario.setCodigoRecuperacionHash(derivarClave(codigo));
        usuario.setRecuperacionExpiraEpoch(Instant.now().plusSeconds(DURACION_CODIGO_SEGUNDOS).getEpochSecond());
        usuarios.save(usuario);
        // Sin proveedor SMTP configurado, la demo muestra el código. No simula un correo enviado.
        return new RecuperacionResponse("Código de demostración generado. No se envió un correo.", codigo, DURACION_CODIGO_SEGUNDOS);
    }

    @Transactional
    public void restablecerClave(RestablecerRequest solicitud) {
        if (!recuperacionDemoHabilitada) error(HttpStatus.FORBIDDEN, "Recuperación de demostración deshabilitada en nube");
        if (solicitud == null || vacio(solicitud.identificador()) || vacio(solicitud.codigo())) {
            error(HttpStatus.BAD_REQUEST, "Ingresa usuario/correo y código");
        }
        validarClave(solicitud.nuevaClave());
        String identificador = solicitud.identificador().trim();
        UsuarioEntity usuario = usuarios.findByUsernameIgnoreCase(identificador)
                .or(() -> usuarios.findByEmailIgnoreCase(identificador))
                .orElseThrow(() -> respuesta(HttpStatus.BAD_REQUEST, "Código inválido o vencido"));
        Long vence = usuario.getRecuperacionExpiraEpoch();
        String hash = usuario.getCodigoRecuperacionHash();
        if (vence == null || vence < Instant.now().getEpochSecond() || hash == null ||
                !verificarClave(solicitud.codigo(), hash)) {
            error(HttpStatus.BAD_REQUEST, "Código inválido o vencido");
        }
        usuario.setClaveHash(derivarClave(solicitud.nuevaClave()));
        usuario.setCodigoRecuperacionHash(null);
        usuario.setRecuperacionExpiraEpoch(null);
        usuarios.save(usuario);
        sesiones.entrySet().removeIf(entry -> entry.getValue().usuarioId().equals(usuario.getId()));
    }

    @Transactional
    public AuthResponse perfil(String authorization) {
        return respuestaUsuario(requerirSesion(authorization), null);
    }

    @Transactional
    public AuthResponse actualizarPerfil(String authorization, PerfilRequest solicitud) {
        UsuarioEntity usuario = requerirSesion(authorization);
        if (solicitud == null) error(HttpStatus.BAD_REQUEST, "Datos de perfil incompletos");
        String nombre = limpiar(solicitud.nombre());
        String email = limpiar(solicitud.email()).toLowerCase();
        validarNombre(nombre);
        validarEmail(email);
        usuarios.findByEmailIgnoreCase(email).ifPresent(otro -> {
            if (!otro.getId().equals(usuario.getId())) error(HttpStatus.CONFLICT, "Ese correo ya pertenece a otra cuenta");
        });
        if (!vacio(solicitud.nuevaClave())) {
            if (vacio(solicitud.claveActual()) || !verificarClave(solicitud.claveActual(), usuario.getClaveHash())) {
                error(HttpStatus.UNAUTHORIZED, "La contraseña actual no coincide");
            }
            validarClave(solicitud.nuevaClave());
            usuario.setClaveHash(derivarClave(solicitud.nuevaClave()));
        }
        usuario.setNombre(nombre);
        usuario.setEmail(email);
        return respuestaUsuario(usuarios.save(usuario), extraerToken(authorization));
    }

    public void cerrarSesion(String authorization) {
        sesiones.remove(extraerToken(authorization));
    }

    /** Valida sesión y rol para los endpoints de escritura. */
    @Transactional
    public UsuarioEntity requerirRoles(String authorization, String... roles) {
        UsuarioEntity usuario = requerirSesion(authorization);
        for (String rol : roles) if (rol.equals(usuario.getRol())) return usuario;
        error(HttpStatus.FORBIDDEN, "Tu perfil no tiene permiso para esta operación");
        return usuario;
    }

    @Transactional
    private UsuarioEntity requerirSesion(String authorization) {
        String token = extraerToken(authorization);
        Sesion sesion = sesiones.get(token);
        if (sesion == null || sesion.expiraEpoch() < Instant.now().getEpochSecond()) {
            sesiones.remove(token);
            error(HttpStatus.UNAUTHORIZED, "Sesión inválida o vencida. Inicia sesión nuevamente");
        }
        return usuarios.findById(sesion.usuarioId())
                .orElseThrow(() -> respuesta(HttpStatus.UNAUTHORIZED, "La cuenta ya no existe"));
    }

    private AuthResponse emitir(UsuarioEntity usuario) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(token, new Sesion(usuario.getId(), Instant.now().plusSeconds(DURACION_SESION_SEGUNDOS).getEpochSecond()));
        return respuestaUsuario(usuario, token);
    }

    private AuthResponse respuestaUsuario(UsuarioEntity usuario, String token) {
        return new AuthResponse(usuario.getId(), usuario.getUsername(), usuario.getNombre(),
                usuario.getEmail(), usuario.getRol(), token);
    }

    private static String extraerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
            error(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        return authorization.substring(7).trim();
    }

    private String derivarClave(String clave) {
        try {
            byte[] salt = new byte[16];
            random.nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), salt, ITERACIONES, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo proteger la contraseña", ex);
        }
    }

    private boolean verificarClave(String clave, String almacenada) {
        try {
            String[] partes = almacenada.split(":", 2);
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), salt, ITERACIONES, esperado.length * 8);
            byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return MessageDigest.isEqual(esperado, calculado);
        } catch (Exception ex) {
            return false;
        }
    }

    private static void validarNombre(String nombre) {
        if (nombre.length() < 3 || nombre.length() > 100) error(HttpStatus.BAD_REQUEST, "El nombre debe tener entre 3 y 100 caracteres");
    }
    private static void validarEmail(String email) {
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || email.length() > 160) {
            error(HttpStatus.BAD_REQUEST, "Ingresa un correo válido");
        }
    }
    private static void validarClave(String clave) {
        if (clave == null || clave.length() < 8 || clave.length() > 72) {
            error(HttpStatus.BAD_REQUEST, "La contraseña debe tener entre 8 y 72 caracteres");
        }
    }
    private static String limpiar(String value) { return value == null ? "" : value.trim(); }
    private static boolean vacio(String value) { return value == null || value.isBlank(); }
    private static ResponseStatusException respuesta(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
    private static void error(HttpStatus estado, String mensaje) {
        throw respuesta(estado, mensaje);
    }
}
