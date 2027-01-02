package com.trafficinspector.apikey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import com.trafficinspector.TestDatabaseConfig;
import com.trafficinspector.security.SecretTokens;

@Tag("Database")
@Transactional
@SpringBootTest
@Import(TestDatabaseConfig.class)
class ApiKeyServiceTest {

    @Autowired
    private ApiKeyService apiKeyService;
    @Autowired
    private SecretTokens secretTokens;
    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void onlyHashOfKeyIsStored() {
        long customerId = createCustomer("AAAAA", "aaaaa@example.com");

        CreatedApiKeyResponse created = apiKeyService.create(customerId, "live server");

        String storedHash = jdbcClient.sql("select key_hash from api_keys where id = :id")
            .param("id", created.id())
            .query(String.class)
            .single();
        assertEquals(secretTokens.hash(created.key()), storedHash);
        assertNotEquals(created.key(), storedHash);
    }

    @Test
    void twoKeysAreDifferent() {
        long customerId = createCustomer("BBBBB", "bbbbb@example.com");

        CreatedApiKeyResponse first = apiKeyService.create(customerId, "live server");
        CreatedApiKeyResponse second = apiKeyService.create(customerId, "test laptop");

        assertNotEquals(first.key(), second.key());
    }

    private long createCustomer(String name, String email) {
        return jdbcClient.sql("""
                insert into customers (name, email, password_hash)
                values (:name, :email, 'fake-hash')
                returning id
                """)
            .param("name", name)
            .param("email", email)
            .query(Long.class)
            .single();
    }
}
