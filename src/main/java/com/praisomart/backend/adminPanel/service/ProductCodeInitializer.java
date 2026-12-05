package com.praisomart.backend.adminPanel.service;

import com.praisomart.backend.products.entity.Product;
import com.praisomart.backend.products.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Assigns a default editable store code only when a product has no code.
 * Existing custom product codes are always preserved.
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
        Set<String> usedCodes = new HashSet<>();

        for (Product product : products) {
            String code = product.getProductCode();
            if (code != null && !code.isBlank()) {
                usedCodes.add(code.trim().toUpperCase(Locale.ROOT));
            }
        }

        int assigned = 0;
        for (Product product : products) {
            if (product.getProductCode() != null && !product.getProductCode().isBlank()) {
                continue;
            }

            String base = "PM-" + product.getId();
            String candidate = base;
            int suffix = 2;
            while (usedCodes.contains(candidate.toUpperCase(Locale.ROOT))) {
                candidate = base + "-" + suffix++;
            }

            product.setProductCode(candidate);
            usedCodes.add(candidate.toUpperCase(Locale.ROOT));
            assigned++;
        }

        if (assigned > 0) {
            productRepository.saveAll(products);
            productRepository.flush();
            log.info("Assigned default editable product codes to {} products.", assigned);
        } else {
            log.info("All products already have product codes; existing codes were preserved.");
        }
    }
}
