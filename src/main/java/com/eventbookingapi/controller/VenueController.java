package com.eventbookingapi.controller;


import com.eventbookingapi.dto.VenueRequest;
import com.eventbookingapi.dto.VenueResponse;
import com.eventbookingapi.service.VenueService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    @GetMapping
    public List<VenueResponse> getAllVenues() {
        return venueService.getAllVenues();
    }

    @GetMapping("/{id}")
    public VenueResponse getVenueById(@PathVariable Long id) {
        return venueService.getVenueById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenueResponse createVenue(@Valid @RequestBody VenueRequest request) {
        return venueService.createVenue(request);
    }

    @PutMapping("/{id}")
    public VenueResponse updateVenue(@PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return venueService.updateVenue(id, request);
    }
}

