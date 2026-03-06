package com.booking.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovieShowsResponseDto {
    private Long movieId;
    private String movieTitle;
    private String genre;
    private String language;
    private String rating;
    private Integer durationMinutes;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate searchDate;

    private String city;
    private List<TheatreShowDto> theatres;
    private int totalShowsFound;
}
