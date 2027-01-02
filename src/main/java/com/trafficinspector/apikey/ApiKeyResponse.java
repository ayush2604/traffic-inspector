package com.trafficinspector.apikey;

import java.time.Instant;

record ApiKeyResponse(long id, String label, Instant createdAt, Instant revokedAt) {}
