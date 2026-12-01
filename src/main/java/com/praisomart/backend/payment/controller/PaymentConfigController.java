package com.praisomart.backend.payment.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PaymentConfigController {

    @Value("${razorpay.key.id:}")
    private String keyId;

    @GetMapping("/config")
    public ResponseEntity<Map<String, String>> getPublicConfig() {
        if (keyId == null || keyId.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .cacheControl(CacheControl.noStore())
                    .body(Map.of("error", "Razorpay is not configured"));
        }

        // Only the public Key ID is returned. The Key Secret never leaves the backend.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("keyId", keyId));
    }
}
