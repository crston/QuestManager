package com.gmail.bobason01.questmanager.gui.event;

import com.gmail.bobason01.questmanager.gui.Basis;

import java.util.Objects;

public final class EventConfig {
    public String eventName;
    public String checkKey;
    public Operator operator;
    public String valueRaw;
    public boolean custom;
    public Basis basis;
    public String actionbar;
    public String titlemsg;

    public EventConfig copy() {
        EventConfig c = new EventConfig();
        c.eventName = eventName;
        c.checkKey = checkKey;
        c.operator = operator;
        c.valueRaw = valueRaw;
        c.custom = custom;
        c.basis = basis;
        c.actionbar = actionbar;
        c.titlemsg = titlemsg;
        return c;
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EventConfig e)) return false;
        return custom == e.custom &&
                Objects.equals(eventName, e.eventName) &&
                Objects.equals(checkKey, e.checkKey) &&
                operator == e.operator &&
                Objects.equals(valueRaw, e.valueRaw) &&
                basis == e.basis &&
                Objects.equals(actionbar, e.actionbar) &&
                Objects.equals(titlemsg, e.titlemsg);
    }

    @Override public int hashCode() {
        return Objects.hash(eventName, checkKey, operator, valueRaw, custom, basis, actionbar, titlemsg);
    }
}
