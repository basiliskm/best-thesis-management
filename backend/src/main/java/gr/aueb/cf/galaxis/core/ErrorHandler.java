package gr.aueb.cf.galaxis.core;

import gr.aueb.cf.galaxis.core.exceptions.AppGenericException;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.dto.ErrorResponseDTO;
import gr.aueb.cf.galaxis.dto.ValidationErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class ErrorHandler extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        log.warn("Validation failed. Fields={}", errors.keySet());
        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponseDTO("VALIDATION_ERROR", "Some fields are invalid.", errors));
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
                                                                          HttpHeaders headers,
                                                                          HttpStatusCode status,
                                                                          WebRequest request) {
        log.warn("Upload too large. Message={}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(new ErrorResponseDTO("FILE_TOO_LARGE", "The file must be at most 5 MB."));
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException e,
                                                                     HttpHeaders headers,
                                                                     HttpStatusCode status,
                                                                     WebRequest request) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponseDTO("MISSING_FILE", "The request has no '" + e.getRequestPartName() + "' file."));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuthentication(AuthenticationException e) {
        ErrorResponseDTO body = switch (e) {
            case BadCredentialsException ex -> new ErrorResponseDTO("INVALID_CREDENTIALS",
                    "Wrong username or password, or the account is temporarily locked.");
            case DisabledException ex -> new ErrorResponseDTO("ACCOUNT_DISABLED", "This account is deactivated.");
            default -> new ErrorResponseDTO("AUTHENTICATION_ERROR", "Authentication failed.");
        };
        log.warn("Authentication failed: {}", body.code());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(VerificationException.class)
    public ResponseEntity<ErrorResponseDTO> handleVerification(VerificationException e) {
        return respond(e.getStatus(), e);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException e) {
        log.warn("Access denied. Message={}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponseDTO("ACCESS_DENIED", "You are not allowed to access this resource."));
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadSort(PropertyReferenceException e) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponseDTO("INVALID_SORT", "Cannot sort by '" + e.getPropertyName() + "'."));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(EntityNotFoundException e) {
        return respond(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(EntityInvalidArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidArgument(EntityInvalidArgumentException e) {
        return respond(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(EntityAlreadyExistsException.class)
    public ResponseEntity<ErrorResponseDTO> handleAlreadyExists(EntityAlreadyExistsException e) {
        return respond(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(EntityInvalidStateException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidState(EntityInvalidStateException e) {
        return respond(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(EntityNotAuthorizedException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotAuthorized(EntityNotAuthorizedException e) {
        return respond(HttpStatus.FORBIDDEN, e);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleConcurrentChange(OptimisticLockingFailureException e) {
        log.warn("Concurrent change. Message={}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponseDTO("CONCURRENT_CHANGE",
                        "Someone else changed this at the same time. Reload and try again."));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataAccess(DataAccessException e) {
        log.warn("Data access failed. Message={}", e.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponseDTO("DATABASE_ERROR", "A database error occurred."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleException(Exception e) {
        log.warn("Unexpected error. Message={}", e.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponseDTO("INTERNAL_SERVER_ERROR", "An unexpected error occurred."));
    }

    private ResponseEntity<ErrorResponseDTO> respond(HttpStatus status, AppGenericException e) {
        log.warn("{}: {}", e.getCode(), e.getMessage());
        return ResponseEntity.status(status).body(new ErrorResponseDTO(e.getCode(), e.getMessage()));
    }
}
