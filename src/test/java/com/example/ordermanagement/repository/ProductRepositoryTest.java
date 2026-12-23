package com.example.ordermanagement.repository;

import com.example.ordermanagement.entity.Product;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void findBySkuAndDetectDuplicate() {
        Product product = saveProduct("SKU-1", "Mouse");

        assertTrue(productRepository.findBySku("SKU-1").isPresent());
        assertTrue(productRepository.existsBySku("SKU-1"));
        assertFalse(productRepository.existsBySkuAndIdNot("SKU-1", product.getId()));
    }

    @Test
    void searchAndPaginate() {
        saveProduct("SKU-1", "Laptop");
        saveProduct("SKU-2", "Laptop Bag");

        var page = productRepository.searchAndFilter("Laptop", true, PageRequest.of(0, 1));

        assertEquals(1, page.getContent().size());
        assertEquals(3, page.getTotalElements());
    }

    @Test
    void findByIdForUpdate() {
        Product product = saveProduct("SKU-LOCK", "Locked Product");

        assertTrue(productRepository.findByIdForUpdate(product.getId()).isPresent());
    }

    private Product saveProduct(String sku, String name) {
        Product product = new Product(
                name, sku, "Test description",
                new BigDecimal("10.00"), 10, true);
        return productRepository.saveAndFlush(product);
    }
}
