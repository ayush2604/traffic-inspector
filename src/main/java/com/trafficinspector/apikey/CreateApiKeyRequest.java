package com.trafficinspector.apikey;

import jakarta.validation.constraints.NotBlank;

record CreateApiKeyRequest(@NotBlank String label) {}
