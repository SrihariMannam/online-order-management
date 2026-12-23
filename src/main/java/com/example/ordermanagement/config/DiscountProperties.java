package com.example.ordermanagement.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "orders.discount")
public class DiscountProperties {
    private BigDecimal firstThreshold = new BigDecimal("5000.00");
    private BigDecimal secondThreshold = new BigDecimal("10000.00");
    private BigDecimal firstRate = new BigDecimal("0.05");
    private BigDecimal secondRate = new BigDecimal("0.10");
    public BigDecimal getFirstThreshold() { return firstThreshold; }
    public void setFirstThreshold(BigDecimal value) { firstThreshold = value; }
    public BigDecimal getSecondThreshold() { return secondThreshold; }
    public void setSecondThreshold(BigDecimal value) { secondThreshold = value; }
    public BigDecimal getFirstRate() { return firstRate; }
    public void setFirstRate(BigDecimal value) { firstRate = value; }
    public BigDecimal getSecondRate() { return secondRate; }
    public void setSecondRate(BigDecimal value) { secondRate = value; }
}
