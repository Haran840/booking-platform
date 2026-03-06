package com.booking.repository;

import com.booking.model.ShowSeatInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ShowSeatInventoryRepository extends JpaRepository<ShowSeatInventory, Long> {

    @Query("""
            SELECT ssi FROM ShowSeatInventory ssi
            JOIN FETCH ssi.seat s
            WHERE ssi.show.id = :showId
            AND ssi.status = 'AVAILABLE'
            ORDER BY s.rowNumber, s.seatNumber
            """)
    List<ShowSeatInventory> findAvailableSeats(@Param("showId") Long showId);

    @Query("""
            SELECT ssi FROM ShowSeatInventory ssi
            WHERE ssi.show.id = :showId
            AND ssi.seat.id IN :seatIds
            """)
    List<ShowSeatInventory> findBySeatIds(
            @Param("showId") Long showId,
            @Param("seatIds") List<Long> seatIds
    );

    /**
     * Scheduled job calls this to release expired seat locks.
     */
    @Modifying
    @Query("""
            UPDATE ShowSeatInventory ssi
            SET ssi.status = 'AVAILABLE', ssi.lockedByBookingId = null, ssi.lockedUntil = null
            WHERE ssi.status = 'LOCKED' AND ssi.lockedUntil < :now
            """)
    int releaseExpiredLocks(@Param("now") LocalDateTime now);
}
