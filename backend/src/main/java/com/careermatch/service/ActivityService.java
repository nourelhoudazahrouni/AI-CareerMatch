package com.careermatch.service;

import com.careermatch.model.ActivityLog;
import com.careermatch.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

/** Enregistre les actions importantes dans l'historique d'activité. */
@Service
public class ActivityService {

    private final ActivityLogRepository repository;

    public ActivityService(ActivityLogRepository repository) {
        this.repository = repository;
    }

    public void log(String actor, String action, String details) {
        repository.save(new ActivityLog(actor, action, details));
    }
}
