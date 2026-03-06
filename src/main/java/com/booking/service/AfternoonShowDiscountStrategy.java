package com.booking.service;

import com.booking.model.Booking;
import com.booking.model.Show;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Applies a 20% discount on afternoon shows (12:00 PM - 4:00 PM).
 */
@Component
public class AfternoonShowDiscountStrategy implements DiscountStrategy {

    private static final BigDecimal AFTERNOON_DISCOUNT_RATE = new BigDecimal("0.20");

    @Override
    public boolean isApplicable(Show show, int totalTickets) {
        return show.isAfternoonShow();
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal baseAmount, int totalTickets) {
        return baseAmount.multiply(AFTERNOON_DISCOUNT_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Booking.OfferType getOfferType() {
        return Booking.OfferType.AFTERNOON_DISCOUNT;
    }
}
