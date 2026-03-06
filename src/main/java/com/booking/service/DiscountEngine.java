package com.booking.service;

import com.booking.model.Booking;
import com.booking.model.Show;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Evaluates all registered DiscountStrategy implementations
 * and returns the one that gives the highest saving to the customer.
 */
@Component
public class DiscountEngine {

    private final List<DiscountStrategy> strategies;

    public DiscountEngine(List<DiscountStrategy> strategies) {
        this.strategies = strategies;
    }

    public DiscountResult applyBestDiscount(Show show, BigDecimal baseAmount, int totalTickets) {
        return strategies.stream()
                .filter(s -> s.isApplicable(show, totalTickets))
                .map(s -> new DiscountResult(
                        s.calculateDiscount(baseAmount, totalTickets),
                        s.getOfferType()))
                .max((a, b) -> a.discountAmount().compareTo(b.discountAmount()))
                .orElse(new DiscountResult(BigDecimal.ZERO, Booking.OfferType.NONE));
    }

    public record DiscountResult(BigDecimal discountAmount, Booking.OfferType offerType) {}
}
