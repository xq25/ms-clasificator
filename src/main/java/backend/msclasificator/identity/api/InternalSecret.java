package backend.msclasificator.identity.api;

import backend.msclasificator.identity.application.exception.InvalidSecretException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Comprueba la cabecera secretKey de las rutas internas que llama ms-security (ADR-015). Sin ms.secret.key
 * configurada el servicio no arranca: una clave vacía dejaría las rutas abiertas o cerradas sin aviso.
 */
@Component
public class InternalSecret {

    private final byte[] expected;

    public InternalSecret(@Value("${ms.secret.key:}") String secretKey) {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("Falta ms.secret.key: define MS_SECRET_KEY con el mismo valor que en ms-security");
        }
        this.expected = secretKey.getBytes(StandardCharsets.UTF_8);
    }

    /** @throws InvalidSecretException (401) si falta o no coincide; compara en tiempo constante. */
    public void require(String received) {
        if (received == null || !MessageDigest.isEqual(this.expected, received.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidSecretException("Acceso interno no autorizado");
        }
    }
}
