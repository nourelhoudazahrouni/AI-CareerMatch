package com.careermatch.service;

import com.careermatch.model.Notification;
import com.careermatch.model.User;
import com.careermatch.repository.NotificationRepository;
import org.springframework.stereotype.Service;

/** Création des notifications envoyées aux utilisateurs. */
@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public void notify(User user, String message) {
        if (user != null) {
            repository.save(new Notification(user, message));
        }
    }
}
