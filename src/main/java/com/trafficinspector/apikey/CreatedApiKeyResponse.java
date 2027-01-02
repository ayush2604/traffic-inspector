package com.trafficinspector.apikey;

import java.time.Instant;

record CreatedApiKeyResponse(long id, String label, String key, Instant createdAt) {
    @Override
    public String toString() {
        String message = "CreatedApiKeyResponse[id=" + id + ",label=" + label + ",key=****,createdAt=" + createdAt + "]";
        return message;
    }
}
