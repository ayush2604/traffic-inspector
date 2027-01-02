package com.trafficinspector.customer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class LoginTokenRepository {
    private final JdbcClient jdbcClient;

    LoginTokenRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    void save(long customerId, String tokenHash, Instant expiresAt) {
        jdbcClient.sql("""
            insert into login_tokens(customer_id, token_hash, expires_at)
            values (:customer_id, :token_hash, :expires_at)
            """)
            .param("customer_id", customerId)
            .param("token_hash", tokenHash)
            .param("expires_at", expiresAt.atOffset(ZoneOffset.UTC))
            .update();
    }

    Optional<Long> findCustomerId(String tokenHash) {
        return jdbcClient.sql("""
            select customer_id from login_tokens where token_hash = :token_hash
            and expires_at > now()
            """)
            .param("token_hash", tokenHash)
            .query(Long.class)
            .optional();
    }
}
