package ru.miet.geopopularity.dto;

import java.math.BigDecimal;

public record ProductOffer(
        String productId,
        String productName,
        String category,
        String shopId,
        String shopName,
        BigDecimal price,
        String season
) {
}
