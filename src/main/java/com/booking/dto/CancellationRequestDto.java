package com.booking.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CancellationRequestDto {

    @NotNull
    private Long bookingId;

    private List<Long> seatIds; // null = cancel entire booking
}
