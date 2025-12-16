package tn.esprit.spring.event.demo.Service;

import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import tn.esprit.spring.event.demo.Model.Event;
import tn.esprit.spring.event.demo.Repository.EventRepository;

import java.util.List;

/**
 * Service class for managing Event entities.
 * Provides CRUD operations, like/dislike functionality, and location-based search.
 * Integrates with EventRepository for data access and handles basic validations.
 */
@Service
public class EventService {

    /**
     * Repository for Event entity persistence operations.
     */
    private final EventRepository repo;

    /**
     * Constructor for dependency injection of EventRepository.
     * @param repo EventRepository instance
     */
    public EventService(EventRepository repo) {
        this.repo = repo;
    }

    /**
     * Retrieves all events from the database.
     * @return List of all Event entities
     */
    public List<Event> findAll() {
        return repo.findAll();
    }

    /**
     * Finds an event by its ID.
     * Throws ResourceNotFoundException if the event does not exist.
     * @param id The ID of the event to retrieve
     * @return The Event entity matching the ID
     */
    public Event findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
    }

    /**
     * Creates a new event and persists it to the database.
     * Initializes nblikes to 0 if null.
     * @param event The Event entity to create
     * @return The saved Event entity
     */
    public Event create(Event event) {
        if (event.getNblikes() == null) event.setNblikes(0); // initialisation
        return repo.save(event);
    }

    /**
     * Updates an existing event by ID.
     * Merges provided fields into the existing entity and saves changes.
     * Initializes nblikes to 0 if not provided.
     * @param id The ID of the event to update
     * @param updated The updated Event data
     * @return The updated Event entity
     */
    public Event update(Long id, Event updated) {
        Event existing = findById(id);

        existing.setTitle(updated.getTitle());
        existing.setDescription(updated.getDescription());
        existing.setDate(updated.getDate());
        existing.setLocation(updated.getLocation());
        existing.setPrice(updated.getPrice());
        existing.setOrganizerid(updated.getOrganizerid());
        existing.setImageUrl(updated.getImageUrl());
        existing.setNbplaces(updated.getNbplaces());
        existing.setNblikes(updated.getNblikes() != null ? updated.getNblikes() : 0);

        return repo.save(existing);
    }

    /**
     * Deletes an event by ID.
     * @param id The ID of the event to delete
     */
    // delete
    public void delete(Long id) {
        repo.deleteById(id);
    }

    /**
     * Increments the like count for an event by ID.
     * Initializes nblikes to 0 if null.
     * @param id The ID of the event to like
     * @return The updated Event entity with incremented nblikes
     */
    // like 👍
    public Event likeEvent(Long id) {
        Event event = findById(id);
        if (event.getNblikes() == null) event.setNblikes(0); // sécurité null
        event.setNblikes(event.getNblikes() + 1);
        return repo.save(event);
    }

    /**
     * Decrements the like count for an event by ID if greater than 0.
     * Initializes nblikes to 0 if null.
     * @param id The ID of the event to dislike
     * @return The updated Event entity with decremented nblikes (if applicable)
     */
    // dislike 👎
    public Event dislikeEvent(Long id) {
        Event event = findById(id);
        if (event.getNblikes() == null) event.setNblikes(0);
        if (event.getNblikes() > 0) {
            event.setNblikes(event.getNblikes() - 1);
        }
        return repo.save(event);
    }

    /**
     * Retrieves events filtered by location.
     * @param location The location string to filter by
     * @return List of Event entities matching the location
     */
    public List<Event> getEventsByLocation(String location) {
        return repo.findByLocation(location);
    }

}