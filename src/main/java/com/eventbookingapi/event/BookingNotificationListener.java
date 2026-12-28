package com.eventbookingapi.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;



@Component
@Slf4j
public class BookingNotificationListener {

    private final List<BookingConfirmedEvent> sentNotifications = new CopyOnWriteArrayList<>();

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        log.info(
                "[ASYNC NOTIFICATION] Booking #{} confirmed for {} at '{}' ({} to {}, total: {} cents) on thread {}",
                event.bookingId(),
                event.userEmail(),
                event.venueName(),
                event.startDate(),
                event.endDate(),
                event.totalPriceCents(),
                Thread.currentThread().getName()
        );
        sentNotifications.add(event);
    }

    public List<BookingConfirmedEvent> getSentNotifications() {
        return List.copyOf(sentNotifications);
    }

    public void clearNotifications() {
        sentNotifications.clear();
    }
}

