package com.booking.service;

import com.booking.dto.*;
import com.booking.exception.BookingException;
import com.booking.exception.ResourceNotFoundException;
import com.booking.exception.SeatUnavailableException;
import com.booking.model.*;
import com.booking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * BookingService handles the core WRITE scenario:
 * Book movie tickets with seat selection, discount calculation, and seat locking.
 *
 * Concurrency Strategy:
 * - Optimistic locking (@Version) on ShowSeatInventory prevents double-booking.
 * - Seats are LOCKED for 10 minutes during payment; released on timeout or cancellation.
 * - @Transactional ensures atomicity — all seats are booked or none.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ShowRepository showRepository;
    private final ShowSeatInventoryRepository seatInventoryRepository;
    private final DiscountEngine discountEngine;

    private static final int SEAT_LOCK_DURATION_MINUTES = 10;

    // ============================================================
    //  WRITE SCENARIO: Book Tickets
    // ============================================================

    @Transactional
    public BookingResponseDto bookTickets(BookingRequestDto request) {
        log.info("Booking request: user={}, show={}, seats={}",
                request.getUserId(), request.getShowId(), request.getSeatIds());

        // 1. Load and validate show
        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        if (show.getStatus() != Show.ShowStatus.SCHEDULED) {
            throw new BookingException("Show is not available for booking: " + show.getStatus());
        }

        if (show.getAvailableSeats() < request.getSeatIds().size()) {
            throw new SeatUnavailableException("Not enough seats available");
        }

        // 2. Lock requested seats (optimistic locking handles race conditions)
        List<ShowSeatInventory> inventoryList =
                seatInventoryRepository.findBySeatIds(request.getShowId(), request.getSeatIds());

        validateAndLockSeats(inventoryList, request.getSeatIds());

        // 3. Calculate pricing with best applicable discount
        BigDecimal baseAmount = show.getBasePrice()
                .multiply(BigDecimal.valueOf(request.getSeatIds().size()));

        DiscountEngine.DiscountResult discountResult =
                discountEngine.applyBestDiscount(show, baseAmount, request.getSeatIds().size());

        BigDecimal finalAmount = baseAmount.subtract(discountResult.discountAmount());

        // 4. Persist booking
        String bookingRef = generateBookingReference();

        Booking booking = Booking.builder()
                .bookingReference(bookingRef)
                .userId(request.getUserId())
                .show(show)
                .totalTickets(request.getSeatIds().size())
                .baseAmount(baseAmount)
                .discountAmount(discountResult.discountAmount())
                .finalAmount(finalAmount)
                .status(Booking.BookingStatus.PENDING)   // moves to CONFIRMED after payment
                .appliedOffer(discountResult.offerType())
                .build();

        booking = bookingRepository.save(booking);

        // 5. Create booked seats and update inventory status
        List<BookedSeat> bookedSeats = new ArrayList<>();
        BigDecimal perSeatPrice = finalAmount.divide(
                BigDecimal.valueOf(request.getSeatIds().size()), 2,
                java.math.RoundingMode.HALF_UP);

        for (ShowSeatInventory inv : inventoryList) {
            inv.setStatus(ShowSeatInventory.SeatStatus.LOCKED);
            inv.setLockedByBookingId(booking.getId());
            inv.setLockedUntil(LocalDateTime.now().plusMinutes(SEAT_LOCK_DURATION_MINUTES));
            seatInventoryRepository.save(inv);

            bookedSeats.add(BookedSeat.builder()
                    .booking(booking)
                    .seat(inv.getSeat())
                    .ticketPrice(perSeatPrice)
                    .status(BookedSeat.BookedSeatStatus.ACTIVE)
                    .build());
        }

        // 6. Update show availability count
        show.setAvailableSeats(show.getAvailableSeats() - request.getSeatIds().size());
        showRepository.save(show);

        log.info("Booking created: ref={}, amount={}, discount={}",
                bookingRef, finalAmount, discountResult.discountAmount());

        return buildBookingResponse(booking, bookedSeats, show, discountResult);
    }

    // ============================================================
    //  WRITE SCENARIO: Cancel Tickets (full or partial)
    // ============================================================

    @Transactional
    public CancellationResponseDto cancelBooking(CancellationRequestDto request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new BookingException("Booking is already cancelled");
        }

        BigDecimal refundAmount;

        if (request.getSeatIds() == null || request.getSeatIds().isEmpty()) {
            // Full cancellation
            refundAmount = cancelFullBooking(booking);
        } else {
            // Partial cancellation
            refundAmount = cancelPartialBooking(booking, request.getSeatIds());
        }

        return CancellationResponseDto.builder()
                .bookingReference(booking.getBookingReference())
                .status(booking.getStatus().name())
                .refundAmount(refundAmount)
                .message("Cancellation successful. Refund of ₹" + refundAmount + " will be processed.")
                .build();
    }

    private BigDecimal cancelFullBooking(Booking booking) {
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // Release all seats back to available
        List<ShowSeatInventory> inventoryItems =
                seatInventoryRepository.findBySeatIds(
                        booking.getShow().getId(),
                        booking.getBookedSeats().stream()
                                .map(bs -> bs.getSeat().getId())
                                .collect(Collectors.toList())
                );

        inventoryItems.forEach(inv -> {
            inv.setStatus(ShowSeatInventory.SeatStatus.AVAILABLE);
            inv.setLockedByBookingId(null);
            inv.setLockedUntil(null);
        });
        seatInventoryRepository.saveAll(inventoryItems);

        // Restore show availability
        Show show = booking.getShow();
        show.setAvailableSeats(show.getAvailableSeats() + booking.getTotalTickets());
        showRepository.save(show);

        return booking.getFinalAmount();  // Full refund
    }

    private BigDecimal cancelPartialBooking(Booking booking, List<Long> seatIdsToCancel) {
        // Mark specific seats as cancelled, refund proportionally
        BigDecimal perSeatRefund = booking.getFinalAmount()
                .divide(BigDecimal.valueOf(booking.getTotalTickets()), 2,
                        java.math.RoundingMode.HALF_UP);

        long cancelledCount = booking.getBookedSeats().stream()
                .filter(bs -> seatIdsToCancel.contains(bs.getSeat().getId()))
                .peek(bs -> bs.setStatus(BookedSeat.BookedSeatStatus.CANCELLED))
                .count();

        booking.setStatus(Booking.BookingStatus.PARTIALLY_CANCELLED);
        bookingRepository.save(booking);

        return perSeatRefund.multiply(BigDecimal.valueOf(cancelledCount));
    }

    // ============================================================
    //  Helpers
    // ============================================================

    private void validateAndLockSeats(List<ShowSeatInventory> inventoryList, List<Long> requestedSeatIds) {
        if (inventoryList.size() != requestedSeatIds.size()) {
            throw new SeatUnavailableException("One or more requested seats not found for this show");
        }

        List<Long> unavailableSeats = inventoryList.stream()
                .filter(inv -> inv.getStatus() != ShowSeatInventory.SeatStatus.AVAILABLE)
                .map(inv -> inv.getSeat().getId())
                .collect(Collectors.toList());

        if (!unavailableSeats.isEmpty()) {
            throw new SeatUnavailableException("Seats already booked or locked: " + unavailableSeats);
        }
    }

    private String generateBookingReference() {
        String date = java.time.LocalDate.now().toString().replace("-", "");
        String unique = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "BK" + date + unique;
    }

    private BookingResponseDto buildBookingResponse(
            Booking booking, List<BookedSeat> bookedSeats,
            Show show, DiscountEngine.DiscountResult discount) {

        List<SeatInfoDto> seatInfos = bookedSeats.stream()
                .map(bs -> SeatInfoDto.builder()
                        .seatId(bs.getSeat().getId())
                        .rowNumber(bs.getSeat().getRowNumber())
                        .seatNumber(bs.getSeat().getSeatNumber())
                        .category(bs.getSeat().getCategory().name())
                        .price(bs.getTicketPrice())
                        .build())
                .collect(Collectors.toList());

        return BookingResponseDto.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .movieTitle(show.getMovie().getTitle())
                .theatreName(show.getTheatre().getName())
                .showDate(show.getShowDate().toString())
                .showTime(show.getStartTime().toString())
                .totalTickets(booking.getTotalTickets())
                .baseAmount(booking.getBaseAmount())
                .discountAmount(booking.getDiscountAmount())
                .finalAmount(booking.getFinalAmount())
                .appliedOffer(discount.offerType().name())
                .status(booking.getStatus().name())
                .seats(seatInfos)
                .message("Booking created. Please complete payment within 10 minutes.")
                .build();
    }
}
