package com.booking.repository;

import com.booking.model.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ShowRepository extends JpaRepository<Show, Long> {

    /**
     * READ SCENARIO 1:
     * Browse theatres currently running a specific movie in a city on a given date.
     * Includes show timings and availability.
     */
    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.movie m
            JOIN FETCH s.theatre t
            JOIN FETCH s.screen sc
            WHERE m.id = :movieId
            AND t.city = :city
            AND s.showDate = :date
            AND s.status = 'SCHEDULED'
            AND t.status = 'ACTIVE'
            ORDER BY t.name, s.startTime
            """)
    List<Show> findShowsByMovieCityAndDate(
            @Param("movieId") Long movieId,
            @Param("city") String city,
            @Param("date") LocalDate date
    );

    /**
     * Find all shows for a theatre on a given date (used by B2B partners)
     */
    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.movie m
            WHERE s.theatre.id = :theatreId
            AND s.showDate = :date
            ORDER BY s.startTime
            """)
    List<Show> findShowsByTheatreAndDate(
            @Param("theatreId") Long theatreId,
            @Param("date") LocalDate date
    );

    /**
     * Find all shows for a movie across all cities (for movie detail page)
     */
    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.theatre t
            JOIN FETCH s.screen sc
            WHERE s.movie.id = :movieId
            AND s.showDate BETWEEN :fromDate AND :toDate
            AND s.status = 'SCHEDULED'
            ORDER BY t.city, t.name, s.startTime
            """)
    List<Show> findShowsByMovieAndDateRange(
            @Param("movieId") Long movieId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    /**
     * Check for time conflicts before creating a new show (same screen)
     */
    @Query("""
            SELECT COUNT(s) > 0 FROM Show s
            WHERE s.screen.id = :screenId
            AND s.showDate = :date
            AND s.status != 'CANCELLED'
            AND (s.startTime < :endTime AND s.endTime > :startTime)
            """)
    boolean existsTimeConflict(
            @Param("screenId") Long screenId,
            @Param("date") LocalDate date,
            @Param("startTime") java.time.LocalTime startTime,
            @Param("endTime") java.time.LocalTime endTime
    );
}
