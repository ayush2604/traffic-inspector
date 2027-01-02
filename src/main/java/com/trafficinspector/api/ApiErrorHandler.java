package com.trafficinspector.api;

import java.util.HashMap;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.trafficinspector.apikey.ApiKeyNotFoundException;
import com.trafficinspector.customer.EmailAlreadyUsedException;
import com.trafficinspector.customer.InvalidCredentialsException;
import com.trafficinspector.customer.NotLoggedInException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ApiErrorHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidFields(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new HashMap<>();
        for(FieldError error: exception.getBindingResult().getFieldErrors()) {
            fields.put(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, 
            "Some fields are missing or empty."
        );
        problem.setProperty("fields", fields);
        return problem;
    }

    @ExceptionHandler(EmailAlreadyUsedException.class)
    ProblemDetail handleEmailAlreadyExists(EmailAlreadyUsedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT, 
            "This email is already in use."
        );
        return problem;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNAUTHORIZED, 
            "Email or password is wrong."
        );
        return problem;
    }

    @ExceptionHandler(NotLoggedInException.class)
    ProblemDetail handleNotLoggedIn(NotLoggedInException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNAUTHORIZED, 
            "Please log in."
        );
        return problem;
    }

    @ExceptionHandler(ApiKeyNotFoundException.class)
    ProblemDetail handleApiKeyNotFound(ApiKeyNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "You have no active API key with this id.");
    }
}
