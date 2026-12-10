package com.hotel_management.exceptions;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/* Global exception handler — catches exceptions thrown by any controller
   and returns a consistent JSON error response instead of Spring's default HTML.
   The base class knows the status of every request error Spring raises itself (invalid fields,
   unreadable JSON, wrong method, unknown address); without it the catch-all below answered 500 */
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /* 404 — resource not found */
    @ExceptionHandler(MyResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(MyResourceNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /* 409 — reservation/booking date conflict on the same room */
    @ExceptionHandler(ReservationConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ReservationConflictException ex) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    /* 400 — illegal argument from client input */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* 403 — signed in but the role does not allow it; without this the catch-all below answered 500 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleForbidden(AccessDeniedException ex) {
        return buildResponse(HttpStatus.FORBIDDEN, "Access denied");
    }

    /* 429 — sign-in paused after repeated wrong passwords; the message says for how long */
    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<Map<String, Object>> handleTooManyLogins(TooManyLoginAttemptsException ex) {
        return buildResponse(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    /* 409 — the database refused the change: a value taken twice (room number, user name), too long for
       its column, or still linked to another record. The services name the usual cases first; this
       covers two requests at the same moment and whatever they miss, which used to be a 500 */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataConflict(DataIntegrityViolationException ex) {
        return buildResponse(HttpStatus.CONFLICT,
                "The change conflicts with stored data: a value is already taken, too long, or still in use");
    }

    /* 409 — two people saved the same record at the same moment */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> handleConcurrentEdit(OptimisticLockingFailureException ex) {
        return buildResponse(HttpStatus.CONFLICT, "Someone else changed this record meanwhile; reload and try again");
    }

    /* 500 — catch-all for unexpected errors */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    /* 400 for @Valid — say which fields are wrong; the texts are the ones written on the request class */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = ex.getBody();
        problem.setDetail(ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining("; ")));
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /* 400 for a body that cannot be read: name the field and, for a fixed list such as a status, the
       values it takes. "confirmed" instead of CONFIRMED used to get only "Bad Request" */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        String message = "The request could not be read";
        if (ex.getCause() instanceof InvalidFormatException invalid && !invalid.getPath().isEmpty()) {
            String field = invalid.getPath().get(invalid.getPath().size() - 1).getFieldName();
            message = "Invalid value '" + invalid.getValue() + "' for " + field;
            Object[] allowed = invalid.getTargetType().getEnumConstants();
            if (allowed != null) {
                message += "; use one of " + Arrays.stream(allowed).map(String::valueOf)
                        .collect(Collectors.joining(", "));
            }
        }
        return handleExceptionInternal(ex, ProblemDetail.forStatusAndDetail(status, message), headers, status, request);
    }

    /* Every error handled by the base class passes here — give it the same JSON shape as the rest */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> handled = super.handleExceptionInternal(ex, body, headers, status, request);
        if (handled == null) {
            return null;
        }
        HttpStatus httpStatus = HttpStatus.valueOf(status.value());
        String message = handled.getBody() instanceof ProblemDetail problem && problem.getDetail() != null
                ? problem.getDetail()
                : httpStatus.getReasonPhrase();
        return new ResponseEntity<>(errorBody(httpStatus, message), handled.getHeaders(), httpStatus);
    }

    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        return new ResponseEntity<>(errorBody(status, message), status);
    }

    /* Builds a uniform JSON body: { timestamp, status, error, message } */
    private Map<String, Object> errorBody(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return body;
    }
}
