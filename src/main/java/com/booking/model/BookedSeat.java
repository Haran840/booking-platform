package com.booking.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "booked_seats")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookedSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(name = "ticket_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice;  // Individual ticket price after per-seat discount

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookedSeatStatus status;

    public enum BookedSeatStatus {
        ACTIVE, CANCELLED
    }
}
