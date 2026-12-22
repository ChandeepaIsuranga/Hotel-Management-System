package com.hotel.service;

import java.util.List;

/**
 * Generic Repository interface defining standard CRUD operations.
 * Demonstrates:
 * 1. Interface-based Polymorphism.
 * 2. Generic type abstraction (T represents the model type).
 * 3. Consistent data access contracts across all 3 modules.
 * 
 * Implemented by:
 * - UserService (Member 1)
 * - RoomService (Member 2)
 * - ReservationService (Member 3)
 * 
 * Contributed by: Member 3 (System Integration)
 */
public interface Repository<T> {

    /**
     * Retrieves all active entities from the file store.
     */
    List<T> findAll();

    /**
     * Finds a single entity by its unique identifier.
     * 
     * @param id Unique identifier string
     * @return Entity instance if found, or null
     */
    T findById(String id);

    /**
     * Saves a new entity record into the file store (Create operation).
     * 
     * @param entity Entity to persist
     * @return true if successfully saved, false if already exists or error
     */
    boolean save(T entity);

    /**
     * Updates an existing entity record in the file store (Update operation).
     * 
     * @param entity Entity with updated state
     * @return true if updated, false if not found or error
     */
    boolean update(T entity);

    /**
     * Deletes an entity by its identifier from the file store (Delete operation).
     * 
     * @param id Identifier of entity to remove
     * @return true if deleted, false otherwise
     */
    boolean delete(String id);
}
