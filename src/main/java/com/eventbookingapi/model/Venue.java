package com.eventbookingapi.model;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "venues")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(nullable = false)
    private String name;

    @Setter
    @Column(nullable = false)
    private String location;

    @Setter
    @Column(nullable = false)
    private int capacity;

    @Setter
    @Column(name = "base_rate_cents", nullable = false)
    private long baseRateCents;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Venue(String name, String location, int capacity, long baseRateCents) {
        this.name = name;
        this.location = location;
        this.capacity = capacity;
        this.baseRateCents = baseRateCents;
        this.createdAt = Instant.now();
    }
}

