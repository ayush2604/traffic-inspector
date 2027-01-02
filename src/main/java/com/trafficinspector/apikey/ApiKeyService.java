package com.trafficinspector.apikey;

import java.util.List;

import org.springframework.stereotype.Service;

import com.trafficinspector.security.SecretTokens;

@Service
class ApiKeyService {
    private final ApiKeyRepository apiKeyRepository;
    private final SecretTokens secretTokens;

    ApiKeyService(ApiKeyRepository apiKeyRepository, SecretTokens secretTokens) {
        this.apiKeyRepository = apiKeyRepository;
        this.secretTokens = secretTokens;
    }

    CreatedApiKeyResponse create(long customerId, String label) {
        String key = secretTokens.generate();
        ApiKeyResponse saved = apiKeyRepository.save(customerId, label, secretTokens.hash(key));
        return new CreatedApiKeyResponse(saved.id(), saved.label(), key, saved.createdAt());
    }

    List<ApiKeyResponse> list(long customerId) {
        return apiKeyRepository.findByCustomer(customerId);
    }

    void revoke(long customerId, long keyId) {
        if (!apiKeyRepository.revoke(customerId, keyId)) {
            throw new ApiKeyNotFoundException();
        }
    }
}
