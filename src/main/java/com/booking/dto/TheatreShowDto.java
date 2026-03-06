package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TheatreShowDto {
    private Long theatreId;
    private String theatreName;
    private String address;
    private String city;
    private List<ShowSummaryDto> shows;
}
