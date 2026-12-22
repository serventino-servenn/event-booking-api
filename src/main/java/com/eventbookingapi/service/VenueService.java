package com.eventbookingapi.service;


import com.eventbookingapi.dto.VenueRequest;
import com.eventbookingapi.dto.VenueResponse;
import com.eventbookingapi.model.Venue;
import com.eventbookingapi.repository.VenueRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class VenueService {

    private final VenueRepository venueRepository;

    @Transactional(readOnly = true)
    public List<VenueResponse> getAllVenues() {
        return venueRepository.findAll().stream()
                .map(VenueResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VenueResponse getVenueById(Long id) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venue not found: " + id));
        return VenueResponse.from(venue);
    }

    @Transactional
    public VenueResponse createVenue(VenueRequest request) {
        Venue venue = new Venue(
                request.name().trim(),
                request.location().trim(),
                request.capacity(),
                request.baseRateCents()
        );
        return VenueResponse.from(venueRepository.save(venue));
    }

    @Transactional
    public VenueResponse updateVenue(Long id, VenueRequest request) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venue not found: " + id));
        venue.setName(request.name().trim());
        venue.setLocation(request.location().trim());
        venue.setCapacity(request.capacity());
        venue.setBaseRateCents(request.baseRateCents());
        return VenueResponse.from(venueRepository.save(venue));
    }
}

