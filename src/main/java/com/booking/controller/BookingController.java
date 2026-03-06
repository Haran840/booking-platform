package com.booking.controller;

import com.booking.dto.*;
import com.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Book, view and cancel movie tickets")
public class BookingController {

    private final BookingService bookingService;

    /**
     * WRITE SCENARIO: Book movie tickets.
     *
     * POST /api/v1/bookings
     * Body: { showId, userId, seatIds: [1,2,3] }
     *
     * Business Rules Applied:
     * - 50% discount on the 3rd ticket (and every 3rd)
     * - 20% discount on afternoon shows (12pm - 4pm)
     * - Best applicable discount is applied automatically
     */
    @PostMapping
    @Operation(summary = "Book movie tickets with automatic discount calculation")
    public ResponseEntity<BookingResponseDto> bookTickets(
            @RequestBody @Valid BookingRequestDto request) {

        BookingResponseDto response = bookingService.bookTickets(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Cancel booking — full or partial (pass seatIds for partial).
     *
     * POST /api/v1/bookings/cancel
     */
    @PostMapping("/cancel")
    @Operation(summary = "Cancel a booking (full or partial seat cancellation)")
    public ResponseEntity<CancellationResponseDto> cancelBooking(
            @RequestBody CancellationRequestDto request) {

        return ResponseEntity.ok(bookingService.cancelBooking(request));
    }
}
