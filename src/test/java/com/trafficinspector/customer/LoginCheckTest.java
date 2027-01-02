package com.trafficinspector.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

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
class LoginCheckTest {

    @Autowired
    private CustomerService customerService;
    @Autowired
    private LoginService loginService;
    @Autowired
    private LoginCheck loginCheck;

    private static final String PREFIX = "Bearer ";

    @Test
    void validTokenGivesItCustomer() {
        customerService.signUp(new CreateCustomerRequest("Other", "other@example.com", "my-secret-1"));
        CustomerResponse customerResponse = customerService.signUp(new CreateCustomerRequest("AAAAA", "aaaaa@example.com","my-secret-1"));
        LoginResponse loginResponse = loginService.login(new LoginRequest("aaaaa@example.com", "my-secret-1"));
        long customerId = loginCheck.requireCustomerId(PREFIX + loginResponse.token());
        assertEquals(customerResponse.id(), customerId);
    }

    @Test
    void missingHeaderIsRefused() {
        customerService.signUp(new CreateCustomerRequest("BBBBB", "bbbbb@example.com","my-secret-1"));
        loginService.login(new LoginRequest("bbbbb@example.com", "my-secret-1"));
        assertThrows(NotLoggedInException.class, () -> loginCheck.requireCustomerId(null));
    }    

    @Test
    void headerWithoutBearerIsRefused() {
        customerService.signUp(new CreateCustomerRequest("CCCCC", "ccccc@example.com","my-secret-1"));
        LoginResponse loginResponse = loginService.login(new LoginRequest("ccccc@example.com", "my-secret-1"));
        assertThrows(NotLoggedInException.class, () -> loginCheck.requireCustomerId(loginResponse.token()));
    }

    @Test
    void unknownTokenIsRefused() {
        customerService.signUp(new CreateCustomerRequest("DDDDD", "ddddd@example.com","my-secret-1"));
        assertThrows(NotLoggedInException.class, () -> loginCheck.requireCustomerId(PREFIX + "wrong"));
    }
}
