package com.trafficinspector.apikey;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.trafficinspector.TestDatabaseConfig;
import com.trafficinspector.security.SecretTokens;

@Tag("Web")
@Transactional
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfig.class)
class ApiKeyControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ApiKeyService apiKeyService;
    @Autowired
    private SecretTokens secretTokens;
    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void createShowsTheKey() throws Exception {
        long customerId = createCustomer("AAAAA", "aaaaa@example.com");

        mockMvc.perform(post("/v1/api-keys")
                .header("Authorization", logIn(customerId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"label\":\"live server\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.label").value("live server"))
            .andExpect(jsonPath("$.key").exists());
    }

    @Test
    void emptyLabelIsRefused() throws Exception {
        long customerId = createCustomer("BBBBB", "bbbbb@example.com");

        mockMvc.perform(post("/v1/api-keys")
                .header("Authorization", logIn(customerId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"label\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.label").exists());
    }

    @Test
    void nothingWorksWithoutLogin() throws Exception {
        mockMvc.perform(post("/v1/api-keys")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"label\":\"live server\"}"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v1/api-keys"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/v1/api-keys/1"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void listShowsOnlyOwnKeysWithoutTheSecret() throws Exception {
        long customerC = createCustomer("CCCCC", "ccccc@example.com");
        long customerD = createCustomer("DDDDD", "ddddd@example.com");
        apiKeyService.create(customerC, "key of C");
        apiKeyService.create(customerD, "key of D");

        mockMvc.perform(get("/v1/api-keys").header("Authorization", logIn(customerC)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].label").value("key of C"))
            .andExpect(jsonPath("$[0].key").doesNotExist())
            .andExpect(jsonPath("$[0].keyHash").doesNotExist());
    }

    @Test
    void ownKeyCanBeRevokedOnce() throws Exception {
        long customerId = createCustomer("EEEEE", "eeeee@example.com");
        String authorization = logIn(customerId);
        long keyId = apiKeyService.create(customerId, "live server").id();

        mockMvc.perform(delete("/v1/api-keys/" + keyId).header("Authorization", authorization))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/api-keys").header("Authorization", authorization))
            .andExpect(jsonPath("$[0].revokedAt").isNotEmpty());
        mockMvc.perform(delete("/v1/api-keys/" + keyId).header("Authorization", authorization))
            .andExpect(status().isNotFound());
    }

    @Test
    void keyOfAnotherCustomerCannotBeRevoked() throws Exception {
        long customerF = createCustomer("FFFFF", "fffff@example.com");
        long customerG = createCustomer("GGGGG", "ggggg@example.com");
        long keyOfF = apiKeyService.create(customerF, "key of F").id();

        mockMvc.perform(delete("/v1/api-keys/" + keyOfF).header("Authorization", logIn(customerG)))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/v1/api-keys").header("Authorization", logIn(customerF)))
            .andExpect(jsonPath("$[0].revokedAt").isEmpty());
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

    private String logIn(long customerId) {
        String token = secretTokens.generate();
        jdbcClient.sql("""
                insert into login_tokens (customer_id, token_hash, expires_at)
                values (:customer_id, :token_hash, :expires_at)
                """)
            .param("customer_id", customerId)
            .param("token_hash", secretTokens.hash(token))
            .param("expires_at", Instant.now().plus(Duration.ofHours(1)).atOffset(ZoneOffset.UTC))
            .update();
        return "Bearer " + token;
    }
}
