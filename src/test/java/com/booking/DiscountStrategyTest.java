package com.booking;

import com.booking.model.Booking;
import com.booking.model.Show;
import com.booking.service.AfternoonShowDiscountStrategy;
import com.booking.service.DiscountEngine;
import com.booking.service.DiscountStrategy;
import com.booking.service.ThirdTicketDiscountStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Discount Strategy Tests")
class DiscountStrategyTest {

    private DiscountEngine discountEngine;
    private Show afternoonShow;
    private Show eveningShow;

    @BeforeEach
    void setUp() {
        List<DiscountStrategy> strategies = List.of(
                new AfternoonShowDiscountStrategy(),
                new ThirdTicketDiscountStrategy()
        );
        discountEngine = new DiscountEngine(strategies);

        afternoonShow = Show.builder()
                .id(1L)
                .showDate(LocalDate.now())
                .startTime(LocalTime.of(14, 0))
                .basePrice(new BigDecimal("200.00"))
                .status(Show.ShowStatus.SCHEDULED)
                .availableSeats(100)
                .build();

        eveningShow = Show.builder()
                .id(2L)
                .showDate(LocalDate.now())
                .startTime(LocalTime.of(19, 0))
                .basePrice(new BigDecimal("200.00"))
                .status(Show.ShowStatus.SCHEDULED)
                .availableSeats(100)
                .build();
    }

    @Test
    @DisplayName("Afternoon show: 20% discount on 1 ticket")
    void afternoonDiscount_singleTicket() {
        BigDecimal base = new BigDecimal("200.00");
        DiscountEngine.DiscountResult result = discountEngine.applyBestDiscount(afternoonShow, base, 1);

        assertEquals(new BigDecimal("40.00"), result.discountAmount());
        assertEquals(Booking.OfferType.AFTERNOON_DISCOUNT, result.offerType());
    }

    @Test
    @DisplayName("Evening show with 3 tickets: 50% off 3rd ticket")
    void thirdTicketDiscount_eveningShow() {
        BigDecimal base = new BigDecimal("600.00");  // 3 tickets x 200
        DiscountEngine.DiscountResult result = discountEngine.applyBestDiscount(eveningShow, base, 3);

        // 3rd ticket discount: 200 * 0.5 = 100
        assertEquals(new BigDecimal("100.00"), result.discountAmount());
        assertEquals(Booking.OfferType.THIRD_TICKET_DISCOUNT, result.offerType());
    }

    @Test
    @DisplayName("Afternoon show with 3 tickets: best discount wins")
    void bestDiscountApplied_afternoonWith3Tickets() {
        BigDecimal base = new BigDecimal("600.00");  // 3 x 200
        DiscountEngine.DiscountResult result = discountEngine.applyBestDiscount(afternoonShow, base, 3);

        // Afternoon: 600 * 0.20 = 120
        // 3rd ticket: 200 * 0.50 = 100
        // Best = 120 (afternoon wins)
        assertEquals(new BigDecimal("120.00"), result.discountAmount());
        assertEquals(Booking.OfferType.AFTERNOON_DISCOUNT, result.offerType());
    }

    @Test
    @DisplayName("Evening show with 2 tickets: no discount")
    void noDiscount_eveningShowTwoTickets() {
        BigDecimal base = new BigDecimal("400.00");
        DiscountEngine.DiscountResult result = discountEngine.applyBestDiscount(eveningShow, base, 2);

        assertEquals(BigDecimal.ZERO, result.discountAmount());
        assertEquals(Booking.OfferType.NONE, result.offerType());
    }

    @ParameterizedTest
    @CsvSource({
            "12:00, true",
            "13:30, true",
            "15:59, true",
            "16:00, false",
            "09:00, false",
            "19:00, false"
    })
    @DisplayName("Afternoon show detection at various times")
    void afternoonShowDetection(String time, boolean expected) {
        Show show = Show.builder()
                .startTime(LocalTime.parse(time))
                .build();
        assertEquals(expected, show.isAfternoonShow());
    }
}
