package backend.msclasificator.identity.application.exception;

// Una ruta interna sin la secretKey correcta (ADR-015). Se traduce a 401.
public class InvalidSecretException extends RuntimeException {

    public InvalidSecretException(String message) {
        super(message);
    }
}
