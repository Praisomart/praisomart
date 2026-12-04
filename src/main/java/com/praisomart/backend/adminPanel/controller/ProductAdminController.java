package com.praisomart.backend.adminPanel.controller;

import com.praisomart.backend.adminPanel.dto.ProductRequestDTO;
import com.praisomart.backend.adminPanel.dto.ProductAdminResponseDTO;
import com.praisomart.backend.adminPanel.service.ProductServiceAdmin;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/products")
public class ProductAdminController {

    private final ProductServiceAdmin productServiceAdmin;

    public ProductAdminController(ProductServiceAdmin productServiceAdmin) {
        this.productServiceAdmin = productServiceAdmin;
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'MINOR_ADMIN')")
    @PostMapping
    public ResponseEntity<?> createProduct(
            @Valid @RequestBody ProductRequestDTO request) {

        Long productId = productServiceAdmin.createProduct(request);

        return ResponseEntity.ok("Product created successfully with ID: " + productId);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'MINOR_ADMIN')")
    @org.springframework.web.bind.annotation.GetMapping("/{id}")
    public ResponseEntity<com.praisomart.backend.adminPanel.dto.ProductAdminResponseDTO> getProductById(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return ResponseEntity.ok(productServiceAdmin.getProductById(id));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'MINOR_ADMIN')")
    @org.springframework.web.bind.annotation.PutMapping("/{id}")
    public ResponseEntity<ProductAdminResponseDTO> updateProduct(
            @org.springframework.web.bind.annotation.PathVariable Long id,
            @Valid @RequestBody ProductRequestDTO request) {
        return ResponseEntity.ok(productServiceAdmin.updateProduct(id, request));
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProduct(@org.springframework.web.bind.annotation.PathVariable Long id) {
        productServiceAdmin.deleteProduct(id);
        return ResponseEntity.ok("Product archived successfully");
    }
}
