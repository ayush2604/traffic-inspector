package com.trafficinspector.apikey;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.trafficinspector.customer.LoginCheck;

import jakarta.validation.Valid;

@RestController
class ApiKeyController {
    private final LoginCheck loginCheck;
    private final ApiKeyService apiKeyService;

    ApiKeyController(LoginCheck loginCheck, ApiKeyService apiKeyService) {
        this.loginCheck = loginCheck;
        this.apiKeyService = apiKeyService;
    }

    @PostMapping("/v1/api-keys")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedApiKeyResponse create(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody CreateApiKeyRequest request) {
        long customerId = loginCheck.requireCustomerId(authorization);
        return apiKeyService.create(customerId, request.label());
    }

    @GetMapping("/v1/api-keys")
    List<ApiKeyResponse> list(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        long customerId = loginCheck.requireCustomerId(authorization);
        return apiKeyService.list(customerId);
    }

    @DeleteMapping("/v1/api-keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revoke(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long id) {
        long customerId = loginCheck.requireCustomerId(authorization);
        apiKeyService.revoke(customerId, id);
    }
}
