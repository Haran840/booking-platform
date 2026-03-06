package com.booking.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "show_seat_inventory", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"show_id", "seat_id"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ShowSeatInventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus status;

    @Column(name = "locked_by_booking_id")
    private Long lockedByBookingId;  // temporary lock during booking

    @Column(name = "locked_until")
    private java.time.LocalDateTime lockedUntil;  // lock expiry (10 min TTL)

    @Version
    private Long version;  // Optimistic locking for concurrent seat booking

    public enum SeatStatus {
        AVAILABLE, LOCKED, BOOKED, BLOCKED
    }
}
