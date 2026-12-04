package com.praisomart.backend.adminPanel.service;

import com.praisomart.backend.auth.entity.User;
import com.praisomart.backend.address.repository.AddressRepository;
import com.praisomart.backend.auth.repository.OtpVerificationRepository;
import com.praisomart.backend.auth.repository.UserRepository;
import com.praisomart.backend.cart.entity.Cart;
import com.praisomart.backend.cart.repository.CartRepository;
import com.praisomart.backend.exception.BadRequestException;
import com.praisomart.backend.exception.ResourceNotFoundException;
import com.praisomart.backend.wishlist.repository.WishlistRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserAdministrationService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final WishlistRepository wishlistRepository;
    private final OtpVerificationRepository otpVerificationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAdministrationService(
            UserRepository userRepository,
            AddressRepository addressRepository,
            CartRepository cartRepository,
            WishlistRepository wishlistRepository,
            OtpVerificationRepository otpVerificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.cartRepository = cartRepository;
        this.wishlistRepository = wishlistRepository;
        this.otpVerificationRepository = otpVerificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Removes a shopper's login identity and personal contact details while retaining
     * order/payment history. The email and mobile number become available for a new
     * registration. Staff accounts and the acting administrator cannot be removed.
     */
    @Transactional
    public void removeCustomerAccount(Long userId, Long actingAdminId) {
        if (userId == null || userId.equals(actingAdminId)) {
            throw new BadRequestException("You cannot remove your own administrator account.");
        }

        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        if (!"USER".equalsIgnoreCase(customer.getRole())) {
            throw new BadRequestException("Only ordinary customer accounts can be removed.");
        }

        String previousEmail = customer.getEmail();
        String previousPhone = customer.getPhoneNumber();

        // Remove personal shopping data that should not carry into a new account.
        wishlistRepository.deleteByUser(customer);
        addressRepository.deleteByUserId(customer.getId());
        List<Cart> carts = cartRepository.findAllByUserId(customer.getId());
        if (!carts.isEmpty()) {
            cartRepository.deleteAll(carts);
        }

        // Remove outstanding OTPs so they cannot be reused for the retired identity.
        if (previousEmail != null && !previousEmail.isBlank()) {
            otpVerificationRepository.deleteByIdentifier(previousEmail);
        }
        if (previousPhone != null && !previousPhone.isBlank()) {
            otpVerificationRepository.deleteByIdentifier(previousPhone);
        }

        // Keep the user row because orders reference it. Replace personally
        // identifiable details and release the original email/mobile for registration.
        customer.setName("Deleted Customer");
        customer.setEmail("u" + customer.getId() + "@x.invalid");
        customer.setPhoneNumber(null);
        customer.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        customer.setRole("DELETED");
        customer.setVerified(false);
        userRepository.save(customer);
    }
}
