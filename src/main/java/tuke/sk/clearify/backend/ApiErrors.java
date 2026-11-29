package tuke.sk.clearify.backend;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Stable, safe API errors. Database diagnostics and credentials are never response payloads. */
@RestControllerAdvice
public class ApiErrors {
    public record Failure(String code) {}
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Failure> rejected(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode())
                .body(new Failure(error.getReason()==null?"REQUEST_REJECTED":error.getReason()));
    }
    @ExceptionHandler(tuke.sk.clearify.backend.integration.IntegrationFailure.class)
    public ResponseEntity<Failure> integrationUnavailable(tuke.sk.clearify.backend.integration.IntegrationFailure error) {
        return ResponseEntity.status(503).body(new Failure(error.code()));
    }
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Failure> unavailable(DataAccessException error) {
        return ResponseEntity.status(503).body(new Failure("DATA_UNAVAILABLE"));
    }
}
