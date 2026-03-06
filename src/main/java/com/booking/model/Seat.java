package com.booking.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "seats", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"screen_id", "row_number", "seat_number"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "row_number", nullable = false, length = 5)
    private String rowNumber;  // A, B, C...

    @Column(name = "seat_number", nullable = false)
    private Integer seatNumber;  // 1, 2, 3...

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatCategory category;  // REGULAR, PREMIUM, RECLINER

    public enum SeatCategory {
        REGULAR, PREMIUM, RECLINER
    }
}
