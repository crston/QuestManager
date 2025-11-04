package com.gmail.bobason01.questmanager.core.quest;

import java.util.List;

/**
 * QuestStorageAdapter
 * Storage abstraction for quests
 * Implementations must be thread safe or guard their own concurrency
 */
public interface QuestStorageAdapter {

    /**
     * Load all quests from storage
     * May be called on server startup
     */
    List<QuestDefinition> loadAll();

    /**
     * Load a single quest by id
     */
    QuestDefinition load(String id);

    /**
     * Save a quest to storage, overwriting if exists
     */
    boolean save(QuestDefinition def);

    /**
     * Delete a quest from storage by id
     */
    boolean delete(String id);
}
