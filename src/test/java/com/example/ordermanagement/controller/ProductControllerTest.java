package com.example.ordermanagement.controller;

import com.example.ordermanagement.dto.ProductRequest;
import com.example.ordermanagement.dto.ProductResponse;
import com.example.ordermanagement.dto.StockAdjustmentRequest;
import com.example.ordermanagement.service.ProductService;
import tools.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @Test
    void createProduct() throws Exception {
        ProductRequest request = new ProductRequest(
                "Laptop", "LAP-001", "Business laptop",
                new BigDecimal("899.99"), 25, true);
        when(productService.createProduct(any(ProductRequest.class)))
                .thenReturn(new ProductResponse(1L, "Laptop", "LAP-001", "Business laptop",
                        new BigDecimal("899.99"), 25, true));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("LAP-001"));
    }

    @Test
    void rejectInvalidCreateInput() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","sku":"","price":-1,"stockQuantity":-2,"active":true}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getProduct() throws Exception {
        when(productService.getProductById(1L))
                .thenReturn(new ProductResponse(1L, "Laptop", "LAP-001", "Business laptop",
                        new BigDecimal("899.99"), 25, true));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void listProducts() throws Exception {
        ProductResponse response = new ProductResponse(
                1L, "Laptop", "LAP-001", "Business laptop",
                new BigDecimal("899.99"), 25, true);
        when(productService.listProducts(eq("Laptop"), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/api/products")
                        .param("search", "Laptop")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("LAP-001"));
    }

    @Test
    void updateProduct() throws Exception {
        ProductRequest request = new ProductRequest(
                "Laptop", "LAP-001", "Updated",
                new BigDecimal("799.99"), 20, true);
        when(productService.updateProduct(eq(1L), any(ProductRequest.class)))
                .thenReturn(new ProductResponse(1L, "Laptop", "LAP-001", "Updated",
                        new BigDecimal("799.99"), 20, true));

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated"));
    }

    @Test
    void adjustStock() throws Exception {
        when(productService.adjustStock(eq(1L), any(StockAdjustmentRequest.class)))
                .thenReturn(new ProductResponse(1L, "Laptop", "LAP-001", "Business laptop",
                        new BigDecimal("899.99"), 30, true));

        mockMvc.perform(patch("/api/products/1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(30));
    }
}
