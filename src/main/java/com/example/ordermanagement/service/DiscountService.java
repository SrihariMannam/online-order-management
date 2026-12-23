package com.example.ordermanagement.service;

import com.example.ordermanagement.config.DiscountProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class DiscountService {
    private final DiscountProperties properties;
    public DiscountService(DiscountProperties properties) { this.properties = properties; }
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        BigDecimal rate = subtotal.compareTo(properties.getSecondThreshold()) >= 0 ? properties.getSecondRate()
                : subtotal.compareTo(properties.getFirstThreshold()) >= 0 ? properties.getFirstRate() : BigDecimal.ZERO;
        return subtotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
