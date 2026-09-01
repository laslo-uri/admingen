package com.ftn.eventticketing.service;

import org.springframework.stereotype.Service;

import com.ftn.eventticketing.model.Event;
import com.ftn.eventticketing.model.Ticket;
import com.ftn.eventticketing.model.TicketStatus;
import com.ftn.eventticketing.repository.TicketRepository;
import com.ftn.eventticketing.service.generated.AbstractTicketService;

/**
 * Hand-written service (Generation Gap). A paid ticket needs a purchase
 * timestamp; a ticket may not be sold below the event base price.
 */
@Service
public class TicketService extends AbstractTicketService {

    public TicketService(TicketRepository repository) {
        super(repository);
    }

    // ADMIN_GEN_MANUAL_BEGIN beforeSave
    @Override
    protected void beforeSave(Ticket entity) {
        if (entity.getStatus() == TicketStatus.PAID && entity.getPurchasedAt() == null) {
            throw new IllegalArgumentException("A paid ticket needs a purchase timestamp.");
        }

        Event event = entity.getEvent();
        if (event != null && entity.getPrice() != null && event.getBasePrice() != null
                && entity.getPrice().compareTo(event.getBasePrice()) < 0) {
            throw new IllegalArgumentException(
                    "Ticket price must not be lower than the base price of the event.");
        }
    }
    // ADMIN_GEN_MANUAL_END beforeSave
}
