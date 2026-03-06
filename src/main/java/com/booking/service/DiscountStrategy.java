package com.booking.service;

import com.booking.model.Booking;
import com.booking.model.Show;

import java.math.BigDecimal;

/**
 * Strategy Pattern for discount calculation.
 * Each implementation encapsulates one discount rule.
 * New discounts can be added without modifying BookingService (Open/Closed Principle).
 */
public interface DiscountStrategy {
    boolean isApplicable(Show show, int totalTickets);
    BigDecimal calculateDiscount(BigDecimal baseAmount, int totalTickets);
    Booking.OfferType getOfferType();
}
