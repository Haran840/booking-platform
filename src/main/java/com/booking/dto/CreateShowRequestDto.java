package com.booking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateShowRequestDto {

    @NotNull
    private Long movieId;

    @NotNull
    private Long theatreId;

    @NotNull
    private Long screenId;

    @NotNull
    private String showDate;  // yyyy-MM-dd

    @NotNull
    private String startTime; // HH:mm

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal basePrice;
}
