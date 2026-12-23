package com.example.ordermanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.example.ordermanagement.config.DiscountProperties;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountServiceTest {
    private final DiscountService service = new DiscountService(new DiscountProperties());
    @Test void appliesRatesAtThresholds() {
        assertEquals(new BigDecimal("0.00"), service.calculateDiscount(new BigDecimal("4999.99")));
        assertEquals(new BigDecimal("250.00"), service.calculateDiscount(new BigDecimal("5000.00")));
        assertEquals(new BigDecimal("999.95"), service.calculateDiscount(new BigDecimal("9999.50")));
        assertEquals(new BigDecimal("1000.00"), service.calculateDiscount(new BigDecimal("10000.00")));
    }
}
