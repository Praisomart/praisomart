package com.praisomart.backend.adminPanel.service;

import com.praisomart.backend.products.entity.Product;
import com.praisomart.backend.products.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Keeps the legacy product_code column synchronized with the products primary key.
 * The database ID is the single authoritative product identifier.
 */
@Component
public class ProductCodeInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProductCodeInitializer.class);

    private final ProductRepository productRepository;

    public ProductCodeInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Product> products = productRepository.findAll();
        boolean needsSync = products.stream().anyMatch(product ->
                product.getId() != null &&
                !product.getId().toString().equals(product.getProductCode())
        );

        if (!needsSync) {
            log.info("All product identifiers already match their database IDs.");
            return;
        }

        // Move values aside first to avoid collisions with the unique product_code index
        // while existing values are being replaced by another row's numeric ID.
        for (Product product : products) {
            product.setProductCode("TMP-" + UUID.randomUUID());
        }
        productRepository.saveAll(products);
        productRepository.flush();

        for (Product product : products) {
            product.setProductCode(product.getId().toString());
        }
        productRepository.saveAll(products);
        productRepository.flush();

        log.info("Synchronized {} product codes with their database IDs.", products.size());
    }
}
