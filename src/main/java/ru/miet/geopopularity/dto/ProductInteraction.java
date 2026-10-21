package ru.miet.geopopularity.dto;

public record ProductInteraction(
        ProductOffer offer,
        String action,
        int quantity
) {
    public ProductInteraction {
        if (offer == null) {
            throw new IllegalArgumentException("Предложение товара обязательно");
        }
        if (!"product_views".equals(action)
                && !"cart_additions".equals(action)
                && !"orders".equals(action)) {
            throw new IllegalArgumentException("Неизвестное действие с товаром: " + action);
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Количество товара должно быть больше нуля");
        }
    }
}
