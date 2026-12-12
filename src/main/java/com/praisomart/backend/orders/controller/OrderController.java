package com.praisomart.backend.orders.controller;

import com.praisomart.backend.auth.entity.User;
import com.praisomart.backend.auth.repository.UserRepository;
import com.praisomart.backend.auth.security.CustomerUserDetails;
import com.praisomart.backend.cart.entity.Cart;
import com.praisomart.backend.cart.entity.CartItem;
import com.praisomart.backend.cart.repository.CartItemRepository;
import com.praisomart.backend.cart.repository.CartRepository;
import com.praisomart.backend.exception.BadRequestException;
import com.praisomart.backend.exception.ResourceNotFoundException;
import com.praisomart.backend.marketing.entity.Coupon;
import com.praisomart.backend.marketing.repository.CouponRepository;
import com.praisomart.backend.orders.entity.Order;
import com.praisomart.backend.orders.entity.OrderItem;
import com.praisomart.backend.orders.repository.OrderRepository;
import com.praisomart.backend.payment.service.PaymentService;
import com.praisomart.backend.auth.service.EmailService;
import com.praisomart.backend.products.entity.ProductVariant;
import com.praisomart.backend.products.repository.ProductVariantRepository;
import jakarta.transaction.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private EmailService emailService;

    @PostMapping("/place")
    @Transactional
    public ResponseEntity<Map<String, Object>> placeOrder(
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            @RequestBody OrderPlaceRequest request) {

        if (userDetails == null) {
            throw new BadRequestException("Please sign in before placing an order.");
        }

        String paymentMode = request.getPaymentMode();
        boolean onlinePayment = "ONLINE".equalsIgnoreCase(paymentMode);
        boolean cashOnDelivery = "COD".equalsIgnoreCase(paymentMode);
        if (!onlinePayment && !cashOnDelivery) {
            throw new BadRequestException("Choose a valid payment method.");
        }

        Long userId = userDetails.getUserId();

        // The Checkout success handler may retry after a slow network response.
        // Return the already-created order instead of deducting stock twice.
        if (onlinePayment && request.getRazorpayPaymentId() != null) {
            Optional<Order> existing = orderRepository.findByRazorpayPaymentId(request.getRazorpayPaymentId());
            if (existing.isPresent()) {
                if (!existing.get().getUser().getId().equals(userId)) {
                    throw new BadRequestException("This payment is already linked to another account.");
                }
                return ResponseEntity.ok(toOrderResponse(existing.get()));
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cart cart = cartRepository.findByUserIdAndIsActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active cart not found"));

        List<CartItem> cartItems = cartItemRepository.findByCartIdAndIsActiveTrue(cart.getId());
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty.");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        List<ProductVariant> selectedVariants = new ArrayList<>();

        Order order = new Order();
        order.setUser(user);
        order.setPaymentMode(onlinePayment ? "ONLINE" : "COD");
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());

        // Read live variant prices. CartItem.price is only a historical snapshot and
        // must never override the current catalogue price during a new purchase.
        for (CartItem item : cartItems) {
            ProductVariant variant = variantRepository.findById(item.getProductVariant().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product variant not found"));

            if (variant.getStock() == null || variant.getStock() < item.getQuantity()) {
                throw new BadRequestException("Not enough stock for: " + variant.getProduct().getName());
            }
            if (variant.getPrice() == null || variant.getPrice().signum() <= 0) {
                throw new BadRequestException("Price is not available for: " + variant.getProduct().getName());
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(variant.getProduct());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setPrice(variant.getPrice());
            orderItem.setAttribute(variant.getAttribute());
            orderItem.setColor(variant.getColor());
            orderItems.add(orderItem);
            selectedVariants.add(variant);

            totalAmount = totalAmount.add(
                    variant.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
            );
        }

        // Validate and apply any coupon using decimal-safe rounding.
        if (request.getCouponCode() != null && !request.getCouponCode().trim().isEmpty()) {
            Coupon coupon = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(request.getCouponCode().trim())
                    .orElseThrow(() -> new BadRequestException("Invalid or expired coupon code"));

            if (coupon.getExpiryDate() != null && coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
                throw new BadRequestException("This coupon code has expired.");
            }

            boolean alreadyUsed = orderRepository.existsByUserIdAndCouponCodeIgnoreCase(userId, coupon.getCode());
            if (alreadyUsed) {
                throw new BadRequestException("You have already used this coupon code. Limit: 1 per user.");
            }

            BigDecimal discount = totalAmount
                    .multiply(BigDecimal.valueOf(coupon.getDiscountPercentage()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.subtract(discount);
            order.setCouponCode(coupon.getCode().toUpperCase());
            order.setDiscountAmount(discount);
        }

        if (totalAmount.signum() <= 0) {
            throw new BadRequestException("The order total must be greater than zero.");
        }

        if (onlinePayment) {
            order.setRazorpayOrderId(request.getRazorpayOrderId());
            order.setRazorpayPaymentId(request.getRazorpayPaymentId());
            try {
                paymentService.verifySuccessfulPayment(
                        request.getRazorpayOrderId(),
                        request.getRazorpayPaymentId(),
                        request.getRazorpaySignature(),
                        totalAmount
                );
                order.setStatus("PAID");
            } catch (Exception ex) {
                throw new BadRequestException(ex.getMessage() == null
                        ? "Payment verification failed. Contact support before retrying payment."
                        : ex.getMessage());
            }
        }

        order.setTotalAmount(totalAmount);
        order.setItems(orderItems);
        order.setUpdatedAt(LocalDateTime.now());

        // Payment verification is complete before stock or cart state is changed.
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem cartItem = cartItems.get(i);
            ProductVariant variant = selectedVariants.get(i);
            variant.setStock(variant.getStock() - cartItem.getQuantity());
            variantRepository.save(variant);

            cartItem.setPrice(variant.getPrice());
            cartItem.setIsActive(false);
            cartItemRepository.save(cartItem);
        }

        Order savedOrder = orderRepository.saveAndFlush(order);

        // Build immutable email data while the JPA transaction is still open,
        // then dispatch only after the database has committed successfully.
        List<EmailService.OrderEmailLine> emailLines = savedOrder.getItems().stream()
                .map(item -> new EmailService.OrderEmailLine(
                        item.getProduct() == null ? "Product" : item.getProduct().getName(),
                        item.getQuantity(),
                        item.getAttribute(),
                        item.getColor(),
                        item.getPrice()
                ))
                .toList();
        String customerEmail = user.getEmail();
        String customerName = user.getName();
        Long confirmedOrderId = savedOrder.getId();
        String confirmedPaymentMode = savedOrder.getPaymentMode();
        String confirmedStatus = savedOrder.getStatus();
        BigDecimal confirmedTotal = savedOrder.getTotalAmount();
        BigDecimal confirmedDiscount = savedOrder.getDiscountAmount();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendOrderConfirmation(
                        customerEmail,
                        customerName,
                        confirmedOrderId,
                        confirmedPaymentMode,
                        confirmedStatus,
                        confirmedTotal,
                        confirmedDiscount,
                        emailLines
                );
            }
        });

        cart.setIsActive(false);
        cartRepository.save(cart);

        // Return a shallow DTO map. Never serialize the bidirectional JPA entity graph.
        return ResponseEntity.ok(toOrderResponse(savedOrder));
    }

    @GetMapping("/validate-coupon")
    public ResponseEntity<?> validateCoupon(
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            @RequestParam String code) {
        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please sign in to apply coupon codes"));
        }
        if (code == null || code.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Coupon code cannot be empty"));
        }
        String cleanCode = code.trim();

        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndIsActiveTrue(cleanCode).orElse(null);
        if (coupon == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid coupon code"));
        }
        if (coupon.getExpiryDate() != null && coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body(Map.of("message", "This coupon code has expired!"));
        }

        boolean alreadyUsed = orderRepository.existsByUserIdAndCouponCodeIgnoreCase(userDetails.getUserId(), coupon.getCode());
        if (alreadyUsed) {
            return ResponseEntity.badRequest().body(Map.of("message", "You have already used this coupon code. Limit: 1 per user."));
        }
        return ResponseEntity.ok(Map.of(
                "code", coupon.getCode(),
                "discountPercentage", coupon.getDiscountPercentage(),
                "message", coupon.getDiscountPercentage() + "% discount applied successfully!"
        ));
    }

    @GetMapping("/my-orders")
    @Transactional
    public ResponseEntity<List<Map<String, Object>>> getMyOrders(@AuthenticationPrincipal CustomerUserDetails userDetails) {
        if (userDetails == null) {
            throw new BadRequestException("User not authenticated.");
        }
        List<Map<String, Object>> response = orderRepository.findByUserId(userDetails.getUserId())
                .stream()
                .map(this::toOrderResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    private Map<String, Object> toOrderResponse(Order order) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", order.getId());
        response.put("status", order.getStatus());
        response.put("paymentMode", order.getPaymentMode());
        response.put("totalAmount", order.getTotalAmount());
        response.put("createdAt", order.getCreatedAt());
        response.put("couponCode", order.getCouponCode());
        response.put("discountAmount", order.getDiscountAmount());

        List<Map<String, Object>> items = new ArrayList<>();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("productId", item.getProduct() == null ? null : item.getProduct().getId());
                itemMap.put("productName", item.getProduct() == null ? "Product" : item.getProduct().getName());
                itemMap.put("quantity", item.getQuantity());
                itemMap.put("price", item.getPrice());
                itemMap.put("attribute", item.getAttribute());
                itemMap.put("color", item.getColor());
                items.add(itemMap);
            }
        }
        response.put("items", items);
        return response;
    }

    public static class OrderPlaceRequest {
        private String paymentMode; // "COD" or "ONLINE"
        private String razorpayOrderId;
        private String razorpayPaymentId;
        private String razorpaySignature;
        private String couponCode;

        public String getPaymentMode() { return paymentMode; }
        public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }
        public String getRazorpayOrderId() { return razorpayOrderId; }
        public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
        public String getRazorpayPaymentId() { return razorpayPaymentId; }
        public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }
        public String getRazorpaySignature() { return razorpaySignature; }
        public void setRazorpaySignature(String razorpaySignature) { this.razorpaySignature = razorpaySignature; }
        public String getCouponCode() { return couponCode; }
        public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    }
}
