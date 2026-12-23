package com.example.ordermanagement.service;

import com.example.ordermanagement.dto.ProductRequest;
import com.example.ordermanagement.dto.StockAdjustmentRequest;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private ProductRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new ProductRequest(
                "Laptop", "LAP-001", "Business laptop",
                new BigDecimal("899.99"), 25, true);
    }

    @Test
    void createProduct() {
        Product saved = product(validRequest);
        saved.setId(1L);
        when(productRepository.existsBySku("LAP-001")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(saved);

        assertEquals("LAP-001", productService.createProduct(validRequest).sku());
    }

    @Test
    void rejectDuplicateSku() {
        when(productRepository.existsBySku("LAP-001")).thenReturn(true);

        assertThrows(ConflictException.class, () -> productService.createProduct(validRequest));
    }

    @Test
    void rejectInvalidRequest() {
        ProductRequest invalid = new ProductRequest(
                "", "SKU", "", new BigDecimal("-1"), -1, true);

        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(invalid));
    }

    @Test
    void missingProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.getProductById(99L));
    }

    @Test
    void adjustStock() {
        Product existing = product(validRequest);
        existing.setId(1L);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));
        when(productRepository.save(existing)).thenReturn(existing);

        assertEquals(20, productService.adjustStock(1L, new StockAdjustmentRequest(-5)).stockQuantity());
    }

    @Test
    void rejectNegativeAdjustedStock() {
        Product existing = product(validRequest);
        existing.setId(1L);
        existing.setStockQuantity(2);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class,
                () -> productService.adjustStock(1L, new StockAdjustmentRequest(-3)));
    }

    @Test
    void searchWithPagination() {
        Product existing = product(validRequest);
        existing.setId(1L);
        Page<Product> page = new PageImpl<>(java.util.List.of(existing), PageRequest.of(0, 20), 1);
        when(productRepository.searchAndFilter(eq("lap"), eq(true), any()))
                .thenReturn(page);

        Page<com.example.ordermanagement.dto.ProductResponse> result =
                productService.listProducts("lap", true, PageRequest.of(0, 20));

        assertEquals(1, result.getTotalElements());
    }

    private Product product(ProductRequest request) {
        return new Product(
                request.name(), request.sku(), request.description(),
                request.price(), request.stockQuantity(), request.active());
    }
}
