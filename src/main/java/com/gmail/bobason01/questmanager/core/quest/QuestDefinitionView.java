package com.gmail.bobason01.questmanager.core.quest;

import java.util.List;

public record QuestDefinitionView(String id, String displayName, List<String> lore) {
    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public List<String> getLore() { return lore; }
}
