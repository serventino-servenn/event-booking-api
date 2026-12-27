package com.eventbookingapi.controller;

import com.eventbookingapi.dto.VenueOccupancyResponse;
import com.eventbookingapi.service.BookingService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final BookingService bookingService;

    @GetMapping("/occupancy")
    public List<VenueOccupancyResponse> getSystemOccupancy() {
        return bookingService.getSystemOccupancy();
    }
}


