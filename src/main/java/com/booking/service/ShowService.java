package com.booking.service;

import com.booking.dto.*;
import com.booking.exception.ResourceNotFoundException;
import com.booking.model.*;
import com.booking.repository.ShowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShowService {

    private final ShowRepository showRepository;
    private final DiscountEngine discountEngine;

    // ============================================================
    //  READ SCENARIO: Browse theatres running a movie in a city
    // ============================================================

    /**
     * Returns all theatres and their show timings for a selected movie, city, and date.
     * Cached in Redis with a 5-minute TTL to handle high read traffic.
     */
    @Cacheable(
            value = "movieShows",
            key = "#movieId + '-' + #city + '-' + #date",
            unless = "#result.totalShowsFound == 0"
    )
    @Transactional(readOnly = true)
    public MovieShowsResponseDto getShowsForMovieInCity(Long movieId, String city, LocalDate date) {
        log.info("Fetching shows for movieId={}, city={}, date={}", movieId, city, date);

        List<Show> shows = showRepository.findShowsByMovieCityAndDate(movieId, city, date);

        if (shows.isEmpty()) {
            return MovieShowsResponseDto.builder()
                    .movieId(movieId)
                    .searchDate(date)
                    .city(city)
                    .theatres(Collections.emptyList())
                    .totalShowsFound(0)
                    .build();
        }

        Movie movie = shows.get(0).getMovie();

        // Group shows by theatre
        Map<Long, List<Show>> showsByTheatre = shows.stream()
                .collect(Collectors.groupingBy(s -> s.getTheatre().getId()));

        List<TheatreShowDto> theatreDtos = showsByTheatre.entrySet().stream()
                .map(entry -> buildTheatreShowDto(entry.getValue()))
                .sorted(Comparator.comparing(TheatreShowDto::getTheatreName))
                .collect(Collectors.toList());

        return MovieShowsResponseDto.builder()
                .movieId(movie.getId())
                .movieTitle(movie.getTitle())
                .genre(movie.getGenre())
                .language(movie.getLanguage())
                .rating(movie.getRating())
                .durationMinutes(movie.getDurationMinutes())
                .searchDate(date)
                .city(city)
                .theatres(theatreDtos)
                .totalShowsFound(shows.size())
                .build();
    }

    private TheatreShowDto buildTheatreShowDto(List<Show> shows) {
        Theatre theatre = shows.get(0).getTheatre();

        List<ShowSummaryDto> showSummaries = shows.stream()
                .map(this::buildShowSummaryDto)
                .collect(Collectors.toList());

        return TheatreShowDto.builder()
                .theatreId(theatre.getId())
                .theatreName(theatre.getName())
                .address(theatre.getAddress())
                .city(theatre.getCity())
                .shows(showSummaries)
                .build();
    }

    private ShowSummaryDto buildShowSummaryDto(Show show) {
        BigDecimal baseAmount = show.getBasePrice();
        DiscountEngine.DiscountResult discount =
                discountEngine.applyBestDiscount(show, baseAmount, 1);  // preview with 1 ticket

        BigDecimal effectivePrice = baseAmount.subtract(discount.discountAmount());

        return ShowSummaryDto.builder()
                .showId(show.getId())
                .startTime(show.getStartTime())
                .endTime(show.getEndTime())
                .availableSeats(show.getAvailableSeats())
                .basePrice(show.getBasePrice())
                .showStatus(show.getStatus().name())
                .afternoonShow(show.isAfternoonShow())
                .appliedOffer(discount.offerType() != Booking.OfferType.NONE
                        ? discount.offerType().name() : null)
                .effectivePrice(effectivePrice)
                .build();
    }

    // ============================================================
    //  WRITE SCENARIO: Show CRUD (B2B - Theatre Partner)
    // ============================================================

    @Transactional
    @CacheEvict(value = "movieShows", allEntries = true)
    public Show createShow(CreateShowRequestDto request, Long theatreId) {
        log.info("Creating show for theatre={}, movie={}, date={}",
                theatreId, request.getMovieId(), request.getShowDate());

        LocalDate showDate = LocalDate.parse(request.getShowDate());
        LocalTime startTime = LocalTime.parse(request.getStartTime());

        // Load entities - in real app inject Movie/Theatre/Screen repositories
        // Simplified here for clarity
        Show show = Show.builder()
                .showDate(showDate)
                .startTime(startTime)
                .basePrice(request.getBasePrice())
                .status(Show.ShowStatus.SCHEDULED)
                .availableSeats(0)  // set after seat inventory allocation
                .build();

        return showRepository.save(show);
    }

    @Transactional
    @CacheEvict(value = "movieShows", allEntries = true)
    public Show updateShow(Long showId, UpdateShowRequestDto request) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + showId));

        if (request.getBasePrice() != null) show.setBasePrice(request.getBasePrice());
        if (request.getShowDate() != null) show.setShowDate(LocalDate.parse(request.getShowDate()));
        if (request.getStartTime() != null) show.setStartTime(LocalTime.parse(request.getStartTime()));
        if (request.getStatus() != null) show.setStatus(Show.ShowStatus.valueOf(request.getStatus()));

        return showRepository.save(show);
    }

    @Transactional
    @CacheEvict(value = "movieShows", allEntries = true)
    public void deleteShow(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + showId));

        if (show.getStatus() == Show.ShowStatus.SCHEDULED) {
            show.setStatus(Show.ShowStatus.CANCELLED);
            showRepository.save(show);
            log.info("Show {} cancelled (soft delete)", showId);
        } else {
            throw new IllegalStateException("Cannot cancel a show in status: " + show.getStatus());
        }
    }
}
