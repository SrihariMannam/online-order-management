package com.example.ordermanagement.service;

import com.example.ordermanagement.dto.ProductRequest;
import com.example.ordermanagement.dto.ProductResponse;
import com.example.ordermanagement.dto.StockAdjustmentRequest;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validateRequest(request);
        if (productRepository.existsBySku(request.sku().trim())) {
            throw new ConflictException("Product SKU already exists: " + request.sku());
        }
        Product product = new Product(
                request.name().trim(),
                request.sku().trim(),
                request.description(),
                request.price(),
                request.stockQuantity(),
                request.active());
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        validateRequest(request);
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        String sku = request.sku().trim();
        if (productRepository.existsBySkuAndIdNot(sku, id)) {
            throw new ConflictException("Product SKU already exists: " + sku);
        }
        product.setName(request.name().trim());
        product.setSku(sku);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setActive(request.active());
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> listProducts(String search, Boolean active, Pageable pageable) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        return productRepository.searchAndFilter(normalizedSearch, active, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public ProductResponse adjustStock(Long id, StockAdjustmentRequest request) {
        if (request == null || request.quantityChange() == null) {
            throw new IllegalArgumentException("quantityChange is required");
        }
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        int adjustedStock = product.getStockQuantity() + request.quantityChange();
        if (adjustedStock < 0) {
            throw new ConflictException("Stock adjustment would result in negative stock");
        }
        product.setStockQuantity(adjustedStock);
        return toResponse(productRepository.save(product));
    }

    private void validateRequest(ProductRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Product request is required");
        }
        if (request.name() == null || request.name().isBlank()
                || request.sku() == null || request.sku().isBlank()) {
            throw new IllegalArgumentException("Name and SKU are required");
        }
        if (request.price() == null || request.price().signum() < 0
                || request.stockQuantity() == null || request.stockQuantity() < 0
                || request.active() == null) {
            throw new IllegalArgumentException("Invalid product values");
        }
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getActive());
    }
}
