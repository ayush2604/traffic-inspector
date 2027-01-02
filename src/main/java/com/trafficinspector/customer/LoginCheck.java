package com.trafficinspector.customer;

import org.springframework.stereotype.Service;

import com.trafficinspector.security.SecretTokens;

@Service
public class LoginCheck {
    private static final String PREFIX = "Bearer ";
    private final LoginTokenRepository loginTokenRepository;
    private final SecretTokens secretTokens;

    LoginCheck(LoginTokenRepository loginTokenRepository, SecretTokens secretTokens) {
        this.loginTokenRepository = loginTokenRepository;
        this.secretTokens = secretTokens;
    }

    public long requireCustomerId(String authorizationHeader) {
        if(authorizationHeader == null || !authorizationHeader.startsWith(PREFIX)) {
            throw new NotLoggedInException();
        }
        String token = authorizationHeader.substring(PREFIX.length());
        String tokenHash = secretTokens.hash(token);
        return loginTokenRepository.findCustomerId(tokenHash).orElseThrow(() -> new NotLoggedInException());
    }
}
