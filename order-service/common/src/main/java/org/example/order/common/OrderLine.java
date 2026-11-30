package org.example.order.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record OrderLine(String id, String productId, int quantity, BigDecimal unitPrice, BigDecimal discount) {
    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity))
                .multiply(BigDecimal.valueOf(100).subtract(discount))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
