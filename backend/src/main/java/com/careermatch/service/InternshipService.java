package com.careermatch.service;

import com.careermatch.model.Internship;
import com.careermatch.repository.ApplicationRepository;
import com.careermatch.repository.FavoriteRepository;
import com.careermatch.repository.InternshipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InternshipService {

    private final InternshipRepository repository;
    private final ApplicationRepository applicationRepository;
    private final FavoriteRepository favoriteRepository;

    public InternshipService(InternshipRepository repository,
                             ApplicationRepository applicationRepository,
                             FavoriteRepository favoriteRepository) {
        this.repository = repository;
        this.applicationRepository = applicationRepository;
        this.favoriteRepository = favoriteRepository;
    }

    public List<Internship> getAll() {
        return repository.findAll();
    }

    public Internship getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public Internship create(Internship internship) {
        internship.setCreatedAt(LocalDateTime.now());
        return repository.save(internship);
    }

    public Internship update(Long id, Internship internship) {

        Internship existing = getById(id);

        if (existing == null) {
            return null;
        }

        existing.setTitle(internship.getTitle());
        existing.setCompany(internship.getCompany());
        existing.setLocation(internship.getLocation());
        existing.setRequiredSkills(internship.getRequiredSkills());
        existing.setDescription(internship.getDescription());

        return repository.save(existing);
    }

    @Transactional
    public boolean delete(Long id) {

        if (!repository.existsById(id)) {
            return false;
        }

        // Supprime d'abord les candidatures et favoris liés à l'offre
        applicationRepository.deleteByInternshipId(id);
        favoriteRepository.deleteByInternshipId(id);
        repository.deleteById(id);
        return true;
    }
}
