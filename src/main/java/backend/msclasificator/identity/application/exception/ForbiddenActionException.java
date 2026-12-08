package backend.msclasificator.identity.application.exception;

// El actor no puede hacer esta acción aunque ms-security le dé permiso de ruta (ADR-014). Se traduce a 403.
public class ForbiddenActionException extends RuntimeException {

    public ForbiddenActionException(String message) {
        super(message);
    }
}
