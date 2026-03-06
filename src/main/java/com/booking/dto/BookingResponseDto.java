package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponseDto {
    private Long bookingId;
    private String bookingReference;
    private String movieTitle;
    private String theatreName;
    private String showDate;
    private String showTime;
    private int totalTickets;
    private BigDecimal baseAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    private String appliedOffer;
    private String status;
    private List<SeatInfoDto> seats;
    private String message;
}
