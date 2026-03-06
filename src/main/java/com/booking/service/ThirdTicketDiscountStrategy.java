package com.booking.service;

import com.booking.model.Booking;
import com.booking.model.Show;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Applies a 50% discount on every 3rd ticket in the booking.
 * Example: 3 tickets -> 1 discounted ticket; 6 tickets -> 2 discounted tickets.
 */
@Component
public class ThirdTicketDiscountStrategy implements DiscountStrategy {

    private static final BigDecimal THIRD_TICKET_DISCOUNT = new BigDecimal("0.50");

    @Override
    public boolean isApplicable(Show show, int totalTickets) {
        return totalTickets >= 3;
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal baseAmountTotal, int totalTickets) {
        if (totalTickets == 0) return BigDecimal.ZERO;

        BigDecimal perTicketPrice = baseAmountTotal.divide(
                BigDecimal.valueOf(totalTickets), 2, RoundingMode.HALF_UP);

        int thirdTicketCount = totalTickets / 3;
        BigDecimal discountPerThirdTicket = perTicketPrice.multiply(THIRD_TICKET_DISCOUNT);

        return discountPerThirdTicket
                .multiply(BigDecimal.valueOf(thirdTicketCount))
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Booking.OfferType getOfferType() {
        return Booking.OfferType.THIRD_TICKET_DISCOUNT;
    }
}
