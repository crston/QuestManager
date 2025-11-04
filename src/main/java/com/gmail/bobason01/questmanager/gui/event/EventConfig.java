package com.gmail.bobason01.questmanager.gui.event;

import com.gmail.bobason01.questmanager.gui.Basis;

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

    public void ensureDefaults() {
        if (eventName == null || eventName.trim().isEmpty()) eventName = "CUSTOM";
        if (checkKey == null) checkKey = "none";
        if (operator == null) operator = Operator.EQ;
        if (valueRaw == null) valueRaw = "none";
        if (basis == null) basis = Basis.SELF;
        if (actionbar == null || actionbar.trim().isEmpty()) actionbar = "none";
        if (titlemsg == null || titlemsg.trim().isEmpty()) titlemsg = "none";
    }

    /** null이나 "null" 같은 위험한 값들을 안전하게 치환 */
    public EventConfig sanitize() {
        if (eventName == null || eventName.trim().isEmpty()) eventName = "CUSTOM";
        if (checkKey == null || checkKey.trim().equalsIgnoreCase("null")) checkKey = "";
        if (operator == null) operator = Operator.EQ;
        if (valueRaw == null || valueRaw.trim().equalsIgnoreCase("null")) valueRaw = "";
        if (actionbar == null || actionbar.trim().isEmpty() || actionbar.equalsIgnoreCase("null")) actionbar = "none";
        if (titlemsg == null || titlemsg.trim().isEmpty() || titlemsg.equalsIgnoreCase("null")) titlemsg = "none";
        if (basis == null) basis = Basis.SELF;
        return this;
    }
}
