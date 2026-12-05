package cl.stockscan.inventario;

/** DTOs de autenticación. No exponen hashes ni códigos de recuperación persistidos. */
public final class AuthDto {
    private AuthDto() {}

    public record RegistroRequest(String nombre, String username, String email, String password) {}
    public record LoginRequest(String identificador, String password) {}
    public record PerfilRequest(String nombre, String email, String claveActual, String nuevaClave) {}
    public record RecuperacionRequest(String identificador) {}
    public record RecuperacionResponse(String mensaje, String codigoDemo, long venceEnSegundos) {}
    public record RestablecerRequest(String identificador, String codigo, String nuevaClave) {}
    public record AuthResponse(String id, String username, String nombre, String email, String rol, String token) {}
}
