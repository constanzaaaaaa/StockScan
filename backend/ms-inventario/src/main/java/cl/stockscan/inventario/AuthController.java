package cl.stockscan.inventario;

import cl.stockscan.inventario.AuthDto.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Endpoints de registro, autenticación, recuperación y edición de perfil. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService servicio;
    public AuthController(AuthService servicio) { this.servicio = servicio; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrar(@RequestBody RegistroRequest solicitud) {
        return servicio.registrar(solicitud);
    }

    @PostMapping("/login")
    public AuthResponse ingresar(@RequestBody LoginRequest solicitud) {
        return servicio.ingresar(solicitud);
    }

    @PostMapping("/recovery/request")
    public RecuperacionResponse solicitarRecuperacion(@RequestBody RecuperacionRequest solicitud) {
        return servicio.solicitarRecuperacion(solicitud);
    }

    @PostMapping("/recovery/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerClave(@RequestBody RestablecerRequest solicitud) {
        servicio.restablecerClave(solicitud);
    }

    @GetMapping("/profile")
    public AuthResponse perfil(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return servicio.perfil(authorization);
    }

    @PutMapping("/profile")
    public AuthResponse actualizarPerfil(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody PerfilRequest solicitud) {
        return servicio.actualizarPerfil(authorization, solicitud);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrarSesion(@RequestHeader(value = "Authorization", required = false) String authorization) {
        servicio.cerrarSesion(authorization);
    }
}
