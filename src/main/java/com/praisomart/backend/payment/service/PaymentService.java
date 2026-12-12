package com.praisomart.backend.payment.service;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class PaymentService {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    public String createOrder(BigDecimal amount, String currency, String receipt) throws RazorpayException {
        RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);

        int amountInPaise = amount.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2).intValueExact();

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountInPaise);
        orderRequest.put("currency", currency);
        orderRequest.put("receipt", receipt);

        Order order = razorpay.orders.create(orderRequest);
        return order.toString();
    }

    /**
     * Verifies the Checkout signature, then confirms the payment against Razorpay's
     * server API. Returns "captured" or "authorized" only when order, amount and
     * currency all match the server-calculated cart total.
     */
    public String verifySuccessfulPayment(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature,
            BigDecimal expectedAmount
    ) throws RazorpayException {
        if (isBlank(razorpayOrderId) || isBlank(razorpayPaymentId) || isBlank(razorpaySignature)) {
            throw new IllegalArgumentException("Payment verification details are incomplete.");
        }

        String generatedSignature = generateSignature(
                razorpayOrderId + "|" + razorpayPaymentId,
                keySecret
        );
        boolean signatureMatches = MessageDigest.isEqual(
                generatedSignature.getBytes(StandardCharsets.US_ASCII),
                razorpaySignature.getBytes(StandardCharsets.US_ASCII)
        );
        if (!signatureMatches) {
            throw new IllegalArgumentException("Razorpay payment signature verification failed.");
        }

        RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);
        Payment payment = razorpay.payments.fetch(razorpayPaymentId);
        JSONObject details = new JSONObject(payment.toString());

        String providerOrderId = details.optString("order_id", "");
        String status = details.optString("status", "").toLowerCase();
        String currency = details.optString("currency", "");
        int paidAmount = details.optInt("amount", -1);
        int expectedAmountInPaise = expectedAmount.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2).intValueExact();

        if (!razorpayOrderId.equals(providerOrderId)) {
            throw new IllegalArgumentException("The payment does not belong to this checkout order.");
        }
        if (paidAmount != expectedAmountInPaise || !"INR".equalsIgnoreCase(currency)) {
            throw new IllegalArgumentException("The payment amount does not match the current order total.");
        }
        if (!"captured".equals(status) && !"authorized".equals(status)) {
            throw new IllegalArgumentException("Razorpay has not confirmed a successful payment.");
        }
        return status;
    }

    private String generateSignature(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to verify Razorpay signature.", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
