package com.booking.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowSearchRequest {
    private Long movieId;
    private String city;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    private String language;
    private String genre;
}
