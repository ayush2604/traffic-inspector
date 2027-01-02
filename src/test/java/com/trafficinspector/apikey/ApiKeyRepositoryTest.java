package com.trafficinspector.apikey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
class ApiKeyRepositoryTest {
    @Autowired
    private ApiKeyRepository apiKeyRepository;
    @Autowired
    private JdbcClient jdbcClient;

    private long createCustomer(String email) {
        return jdbcClient.sql("""
                insert into customers (name, email, password_hash)
                values ('Test', :email, 'fake-hash')
                returning id
                """)
            .param("email", email)
            .query(Long.class)
            .single();
    }

    @Test
    void savedKeyIsActive() {
        long customerId = createCustomer("aaaaa@example.com");

        ApiKeyResponse key = apiKeyRepository.save(customerId, "live server", "fake-key-hash");

        assertTrue(key.id() > 0);
        assertEquals("live server", key.label());
        assertNotNull(key.createdAt());
        assertNull(key.revokedAt());
    }

    @Test
    void keyBelongsToItsCustomer() {
        createCustomer("other@example.com");
        long ashaId = createCustomer("bbbbb@example.com");

        apiKeyRepository.save(ashaId, "live server", "fake-key-hash");

        long storedCustomerId = jdbcClient.sql("select customer_id from api_keys where key_hash = :key_hash")
            .param("key_hash", "fake-key-hash")
            .query(Long.class)
            .single();
        assertEquals(ashaId, storedCustomerId);
    }
}
