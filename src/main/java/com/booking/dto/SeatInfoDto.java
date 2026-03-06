package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatInfoDto {
    private Long seatId;
    private String rowNumber;
    private Integer seatNumber;
    private String category;
    private BigDecimal price;
}
