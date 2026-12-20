package it.slaeditor.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Errori sempre JSON {status,error,message}. Codici HTTP definiti qui (non specificati nella tesi). */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private ResponseEntity<Map<String, Object>> r(HttpStatus s, String m) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("status", s.value());
        b.put("error", s.getReasonPhrase());
        b.put("message", m);
        return ResponseEntity.status(s).body(b);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) { return r(e.getStatus(), e.getMessage()); }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Map<String, Object>> dup(DuplicateKeyException e) { return r(HttpStatus.CONFLICT, "duplicate"); }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> bad(Exception e) { return r(HttpStatus.BAD_REQUEST, "invalid request"); }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> method(Exception e) { return r(HttpStatus.METHOD_NOT_ALLOWED, e.getMessage()); }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Map<String, Object>> nf(Exception e) { return r(HttpStatus.NOT_FOUND, "not found"); }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> other(Exception e) {
        log.error("unhandled", e);
        return r(HttpStatus.INTERNAL_SERVER_ERROR, "internal error");
    }
}
