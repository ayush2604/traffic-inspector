package com.trafficinspector.apikey;

import java.util.List;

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

    List<ApiKeyResponse> findByCustomer(long customerId) {
        return jdbcClient.sql("""
                select id, label, created_at, revoked_at
                from api_keys
                where customer_id = :customer_id
                order by id
                """)
            .param("customer_id", customerId)
            .query(ApiKeyResponse.class)
            .list();
    }

    boolean revoke(long customerId, long keyId) {
        int changedRows = jdbcClient.sql("""
                update api_keys
                set revoked_at = now()
                where id = :id
                  and customer_id = :customer_id
                  and revoked_at is null
                """)
            .param("id", keyId)
            .param("customer_id", customerId)
            .update();
        return changedRows == 1;
    }
}
