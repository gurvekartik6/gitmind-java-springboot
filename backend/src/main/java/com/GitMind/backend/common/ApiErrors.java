package com.GitMind.backend.common;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice
public class ApiErrors {
    private static final Logger log=LoggerFactory.getLogger(ApiErrors.class);
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> api(ApiException e){return problem(e.status(),e.getMessage());}
    @ExceptionHandler({MethodArgumentNotValidException.class,MethodArgumentTypeMismatchException.class,HttpMessageNotReadableException.class})
    ResponseEntity<ProblemDetail> invalid(Exception e){return problem(HttpStatus.BAD_REQUEST,"Invalid request fields.");}
    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception e){
        // Do not log external response bodies, SQL values or credentials.
        log.error("Request failed: {}",e.getClass().getSimpleName());
        return problem(HttpStatus.INTERNAL_SERVER_ERROR,"The request could not be completed.");
    }
    private ResponseEntity<ProblemDetail> problem(HttpStatus status,String detail){return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(ProblemDetail.forStatusAndDetail(status,detail));}
}
