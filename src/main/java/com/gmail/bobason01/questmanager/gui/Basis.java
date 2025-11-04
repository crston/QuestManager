package com.gmail.bobason01.questmanager.gui;

public enum Basis {
    SELF,
    TARGET,
    TRIGGER,
    SERVER;

    public Basis next() {
        switch (this) {
            case SELF: return TARGET;
            case TARGET: return TRIGGER;
            case TRIGGER: return SERVER;
            default: return SELF;
        }
    }
}
