package com.booking.controller;

import com.booking.dto.*;
import com.booking.service.ShowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/shows")
@RequiredArgsConstructor
@Tag(name = "Shows", description = "Browse movie shows and manage show schedules")
public class ShowController {

    private final ShowService showService;

    /**
     * READ SCENARIO 1: Browse theatres showing a movie in a city on a given date.
     *
     * GET /api/v1/shows/browse?movieId=1&city=Mumbai&date=2024-12-20
     */
    @GetMapping("/browse")
    @Operation(summary = "Browse theatres showing a movie in a city on a date")
    public ResponseEntity<MovieShowsResponseDto> browseShows(
            @RequestParam @NotNull Long movieId,
            @RequestParam @NotBlank String city,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(showService.getShowsForMovieInCity(movieId, city, date));
    }

    /**
     * WRITE SCENARIO (B2B): Theatre partner creates a new show.
     *
     * POST /api/v1/shows
     */
    @PostMapping
    @PreAuthorize("hasRole('THEATRE_PARTNER')")
    @Operation(summary = "Create a new show (Theatre Partner only)")
    public ResponseEntity<?> createShow(
            @RequestBody CreateShowRequestDto request,
            @RequestParam Long theatreId) {

        return ResponseEntity.status(201).body(showService.createShow(request, theatreId));
    }

    /**
     * WRITE SCENARIO (B2B): Update show details.
     *
     * PUT /api/v1/shows/{showId}
     */
    @PutMapping("/{showId}")
    @PreAuthorize("hasRole('THEATRE_PARTNER')")
    @Operation(summary = "Update an existing show")
    public ResponseEntity<?> updateShow(
            @PathVariable Long showId,
            @RequestBody UpdateShowRequestDto request) {

        return ResponseEntity.ok(showService.updateShow(showId, request));
    }

    /**
     * WRITE SCENARIO (B2B): Cancel/delete a show.
     *
     * DELETE /api/v1/shows/{showId}
     */
    @DeleteMapping("/{showId}")
    @PreAuthorize("hasRole('THEATRE_PARTNER')")
    @Operation(summary = "Cancel a show (soft delete)")
    public ResponseEntity<Void> deleteShow(@PathVariable Long showId) {
        showService.deleteShow(showId);
        return ResponseEntity.noContent().build();
    }
}
