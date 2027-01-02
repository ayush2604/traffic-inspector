package com.trafficinspector.apikey;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ApiKeyRepository {
    private final JdbcClient jdbcClient;

    ApiKeyRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    ApiKeyResponse save(long customerId, String label, String keyHash) {
        return jdbcClient.sql("""
                insert into api_keys (customer_id, label, key_hash)
                values (:customer_id, :label, :key_hash)
                returning id, label, created_at, revoked_at
                """)
            .param("customer_id", customerId)
            .param("label", label)
            .param("key_hash", keyHash)
            .query(ApiKeyResponse.class)
            .single();
    }
}
