package com.gmail.bobason01.questmanager.core.quest;

import java.io.Closeable;
import java.util.Collection;

public interface QuestStorageAdapter extends Closeable {

    Collection<QuestDefinition> loadAll();

    QuestDefinition load(String id);

    void save(QuestDefinition def);

    void delete(String id);

    void close();
}
