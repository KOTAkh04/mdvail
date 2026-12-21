package com.mindease.service;

import com.mindease.domain.Event;
import com.mindease.domain.User;
import com.mindease.repo.EventRepository;
import org.springframework.stereotype.Service;

/** Records product analytics events. Only names and short labels, never health data. */
@Service
public class EventService {
    private final EventRepository events;

    public EventService(EventRepository events) {
        this.events = events;
    }

    public void track(String name, User user, String value) {
        Long orgId = user != null && user.getOrganization() != null ? user.getOrganization().getId() : null;
        events.save(new Event(name, user == null ? null : user.getId(), orgId, value));
    }
}
