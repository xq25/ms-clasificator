package backend.msclasificator.shared.exception;

import backend.msclasificator.identity.application.exception.ForbiddenActionException;
import backend.msclasificator.identity.application.exception.InvalidSecretException;
import backend.msclasificator.identity.application.exception.SecurityServiceException;
import backend.msclasificator.medicalimage.application.exception.ImageStorageException;
import backend.msclasificator.medicalimage.application.exception.InvalidImageTypeException;

import backend.msclasificator.shared.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.temporal.Temporal;
import java.util.Arrays;
import java.util.Date;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationErrors(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ResponseEntity.badRequest().body(ApiResponse.error(message));
    }

    @ExceptionHandler(ImageStorageException.class)
    public ResponseEntity<ApiResponse<Void>> handleImageStorage(ImageStorageException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error("Error en almacenamiento (" + ex.getProvider() + "): " + ex.getMessage()));
    }

    @ExceptionHandler(SecurityServiceException.class)
    public ResponseEntity<ApiResponse<Void>> handleSecurityService(SecurityServiceException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error(ex.getMessage()));
    }

    // ADR-014: acción no permitida para el actor (p. ej. un paciente que intenta modificar datos clínicos)
    @ExceptionHandler(ForbiddenActionException.class)
    public ResponseEntity<ApiResponse<Void>> handleForbiddenAction(ForbiddenActionException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(ex.getMessage()));
    }

    // ADR-015/ADR-016: ruta interna sin la secretKey correcta
    @ExceptionHandler(InvalidSecretException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidSecret(InvalidSecretException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(InvalidImageTypeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidImageType(InvalidImageTypeException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
    }

    // ------------------------------------------------------------------
    // Errores de formato del cliente (bug #24): antes caían en el genérico y respondían 500
    // ------------------------------------------------------------------

    // Cuerpo ilegible: JSON mal formado, enum o fecha inválidos, tipo incorrecto o cuerpo ausente
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(describeUnreadableBody(ex)));
    }

    // Parámetro de ruta o query con tipo incorrecto (p. ej. /api/datasets/abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        Class<?> required = ex.getRequiredType();
        String expected = required != null && Number.class.isAssignableFrom(required)
                ? "numérico"
                : "de tipo " + (required != null ? required.getSimpleName() : "válido");
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "El parámetro '" + ex.getName() + "' debe ser " + expected + " (recibido: '" + ex.getValue() + "')"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "Falta el parámetro obligatorio '" + ex.getParameterName() + "'"));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingPart(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "Falta la parte obligatoria '" + ex.getRequestPartName() + "'"));
    }

    // Ordenamiento por un campo que no existe (?sortBy=noExiste)
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiResponse<Void>> handlePropertyReference(PropertyReferenceException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(sortByMessage(ex)));
    }

    // Spring traduce la PropertyReferenceException de la consulta a esta excepción de acceso a datos
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDataAccess(InvalidDataAccessApiUsageException ex) {
        if (ex.getCause() instanceof PropertyReferenceException pre) {
            return ResponseEntity.badRequest().body(ApiResponse.error(sortByMessage(pre)));
        }
        return handleGeneric(ex);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Ruta no encontrada: /" + ex.getResourcePath()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.error("Método " + ex.getMethod() + " no permitido para esta ruta"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        String received = ex.getContentType() != null ? ex.getContentType().toString() : "ninguno";
        String supported = ex.getSupportedMediaTypes().isEmpty()
                ? "application/json"
                : ex.getSupportedMediaTypes().stream().map(Object::toString).collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResponse.error("Content-Type '" + received + "' no soportado; use " + supported));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiResponse.error("El archivo supera el tamaño máximo permitido"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        log.error("Error no controlado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Error interno del servidor. Por favor intente más tarde."));
    }

    // ------------------------------------------------------------------

    private static String sortByMessage(PropertyReferenceException ex) {
        return "No se puede ordenar por '" + ex.getPropertyName() + "': no es un campo de " + ex.getType().getType().getSimpleName();
    }

    private static String describeUnreadableBody(HttpMessageNotReadableException ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof InvalidFormatException ife) {
                String field = fieldPath(ife);
                Class<?> target = ife.getTargetType();
                if (target != null && target.isEnum()) {
                    String allowed = Arrays.stream(target.getEnumConstants()).map(Object::toString).collect(Collectors.joining(", "));
                    return "Valor inválido para '" + field + "': '" + ife.getValue() + "'. Valores permitidos: " + allowed;
                }
                if (target != null && (Date.class.isAssignableFrom(target) || Temporal.class.isAssignableFrom(target))) {
                    return "Formato inválido para '" + field + "': '" + ife.getValue() + "'. Use yyyy-MM-dd";
                }
                return "Valor inválido para '" + field + "': '" + ife.getValue() + "'";
            }
            if (t instanceof MismatchedInputException mie) {
                return "Valor de tipo incorrecto para '" + fieldPath(mie) + "'";
            }
        }
        String detail = ex.getMessage() != null ? ex.getMessage() : "";
        if (detail.startsWith("Required request body is missing")) {
            return "Falta el cuerpo de la petición";
        }
        return "El cuerpo de la petición no es un JSON válido";
    }

    private static String fieldPath(JacksonException ex) {
        String path = ex.getPath().stream()
                .map(ref -> ref.getPropertyName() != null ? ref.getPropertyName() : "[" + ref.getIndex() + "]")
                .collect(Collectors.joining("."));
        return path.isEmpty() ? "cuerpo" : path;
    }
}
