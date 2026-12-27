package com.eventbookingapi.repository;


import com.eventbookingapi.model.Booking;
import com.eventbookingapi.model.BookingStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT COUNT(b) > 0
            FROM Booking b
            WHERE b.venue.id = :venueId
              AND b.status = com.eventbookingapi.model.BookingStatus.CONFIRMED
              AND b.startDate <= :endDate
              AND b.endDate >= :startDate
            """)
    boolean existsOverlappingConfirmedBooking(
            @Param("venueId") Long venueId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT b
            FROM Booking b
            JOIN FETCH b.venue
            JOIN FETCH b.user
            WHERE b.user.email = :email
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findAllByUserEmailWithDetails(@Param("email") String email);

    @Query("""
            SELECT b
            FROM Booking b
            JOIN FETCH b.venue
            JOIN FETCH b.user
            WHERE b.id = :id
            """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    List<Booking> findAllByStatus(BookingStatus status);
}
