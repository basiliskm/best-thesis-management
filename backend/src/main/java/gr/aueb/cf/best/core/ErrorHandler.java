package gr.aueb.cf.best.core;

import gr.aueb.cf.best.core.exceptions.AppGenericException;
import gr.aueb.cf.best.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.dto.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
@Slf4j
public class ErrorHandler extends ResponseEntityExceptionHandler {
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
