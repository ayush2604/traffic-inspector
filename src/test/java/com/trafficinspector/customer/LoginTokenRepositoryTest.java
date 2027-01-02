package com.trafficinspector.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import com.trafficinspector.TestDatabaseConfig;

@Tag("Database")
@Transactional
@SpringBootTest
@Import(TestDatabaseConfig.class)
class LoginTokenRepositoryTest {
    
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private JdbcClient jdbcClient;
    @Autowired
    private LoginTokenRepository loginTokenRepository;

    @Test
    void tokenIsSavedForItsCustomer() {
        String passwordHash = "fake-hash";
        String tokenHash = "fake-token-hash";
        CustomerResponse customerResponse = customerRepository.save("AAAAA", "aaaaa@example.com", passwordHash);
        assertTrue(customerResponse.id() > 0);
        loginTokenRepository.save(customerResponse.id(), tokenHash, Instant.now().plus(Duration.ofHours(24)));
        Long customerId = jdbcClient.sql("select customer_id from login_tokens where token_hash = :token_hash")
                                    .param("token_hash",tokenHash)
                                    .query(Long.class)
                                    .single();
        assertEquals(customerResponse.id(), customerId);
    }

    @Test
    void validTokenGivesRightCustomer() {
        String passwordHash = "fake-hash";
        String tokenHash = "fake-token-hash";
        customerRepository.save("Other", "other@example.com", "fake-hash");
        CustomerResponse customerResponse = customerRepository.save("BBBBB", "bbbbb@example.com", passwordHash);
        assertTrue(customerResponse.id() > 0);
        loginTokenRepository.save(customerResponse.id(), tokenHash, Instant.now().plus(Duration.ofHours(24)));
        Long customerIdFromHash = loginTokenRepository.findCustomerId(tokenHash).orElseThrow();
        assertEquals(customerResponse.id(), customerIdFromHash);
    }

    @Test
    void unknownHashGivesAnOptional() {
        String tokenHash = "unknown-token-hash";
        Optional<Long> customerIdFromHash = loginTokenRepository.findCustomerId(tokenHash);
        assertTrue(customerIdFromHash.isEmpty());
    }

    @Test
    void expiredTokenGivesEmptyOptional() {
        String passwordHash = "fake-hash";
        String tokenHash = "fake-token-hash";
        CustomerResponse customerResponse = customerRepository.save("CCCCC", "ccccc@example.com", passwordHash);
        assertTrue(customerResponse.id() > 0);
        loginTokenRepository.save(customerResponse.id(), tokenHash, Instant.now().minus(Duration.ofHours(1)));
        Optional<Long> customerIdFromHash = loginTokenRepository.findCustomerId(tokenHash);
        assertTrue(customerIdFromHash.isEmpty());
    }
}