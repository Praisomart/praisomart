package com.praisomart.backend.payment.controller;

import com.praisomart.backend.payment.dto.PaymentRequest;
import com.praisomart.backend.payment.service.PaymentService;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Value("${razorpay.key.id}")
    private String keyId;

    @PostMapping("/create-order")
    public ResponseEntity<String> createOrder(@RequestBody PaymentRequest request) {
        try {
            String orderJson = paymentService.createOrder(
                    request.getAmount(),
                    request.getCurrency(),
                    request.getReceipt()
            );

            // Expose only the public Key ID used by this backend Razorpay client.
            // The Key Secret remains exclusively on the server.
            JSONObject response = new JSONObject(orderJson);
            response.put("keyId", keyId);

            return ResponseEntity.ok()
                    .header("Content-Type", "application/json")
                    .body(response.toString());
        } catch (RazorpayException e) {
            return ResponseEntity.status(500)
                    .body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
}
