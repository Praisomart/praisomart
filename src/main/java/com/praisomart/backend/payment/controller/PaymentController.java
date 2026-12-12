package com.praisomart.backend.payment.controller;

import com.praisomart.backend.auth.security.CustomerUserDetails;
import com.praisomart.backend.cart.entity.Cart;
import com.praisomart.backend.cart.repository.CartRepository;
import com.praisomart.backend.checkout.dto.CheckoutResponseDTO;
import com.praisomart.backend.checkout.service.CheckoutService;
import com.praisomart.backend.exception.BadRequestException;
import com.praisomart.backend.marketing.entity.Coupon;
import com.praisomart.backend.marketing.repository.CouponRepository;
import com.praisomart.backend.orders.repository.OrderRepository;
import com.praisomart.backend.payment.dto.PaymentRequest;
import com.praisomart.backend.payment.service.PaymentService;
import com.razorpay.RazorpayException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private OrderRepository orderRepository;

    @PostMapping("/create-order")
    public ResponseEntity<String> createOrder(
            @RequestBody PaymentRequest request,
            @AuthenticationPrincipal CustomerUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(401).body("{\"message\":\"Please sign in before payment.\"}");
        }
        // Resolve the active cart from the authenticated session. This also
        // supports already-open browser tabs running a slightly older frontend.
        Cart activeCart = cartRepository.findByUserIdAndIsActiveTrue(userDetails.getUserId())
                .orElseThrow(() -> new BadRequestException("Your cart is empty or has expired. Please refresh it."));

        // Never trust a total calculated in the browser. Recalculate from the
        // authenticated user's current cart and the current variant prices.
        CheckoutResponseDTO checkout = checkoutService.getCheckout(
                activeCart.getId(), userDetails.getUserId());
        BigDecimal payableAmount = checkout.getTotalAmount();

        String couponCode = request.getCouponCode();
        if (couponCode != null && !couponCode.isBlank()) {
            Coupon coupon = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(couponCode.trim())
                    .orElseThrow(() -> new BadRequestException("Invalid or expired coupon code."));
            if (coupon.getExpiryDate() != null && coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
                throw new BadRequestException("This coupon code has expired.");
            }
            if (orderRepository.existsByUserIdAndCouponCodeIgnoreCase(userDetails.getUserId(), coupon.getCode())) {
                throw new BadRequestException("You have already used this coupon code.");
            }
            BigDecimal discount = payableAmount
                    .multiply(BigDecimal.valueOf(coupon.getDiscountPercentage()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            payableAmount = payableAmount.subtract(discount);
        }

        if (payableAmount.signum() <= 0) {
            throw new BadRequestException("The payable amount must be greater than zero.");
        }

        try {
            String order = paymentService.createOrder(
                    payableAmount.setScale(2, RoundingMode.HALF_UP),
                    "INR",
                    request.getReceipt() == null || request.getReceipt().isBlank()
                            ? "praisomart-" + System.currentTimeMillis()
                            : request.getReceipt()
            );
            return ResponseEntity.ok()
                    .header("Content-Type", "application/json")
                    .body(order);
        } catch (RazorpayException e) {
            throw new BadRequestException("Unable to create payment order. Please try again.");
        }
    }
}
