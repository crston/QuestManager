package com.gmail.bobason01.questmanager.gui.event;

import org.bukkit.Material;

public enum Operator {
    GT(">"), EQ("="), LT("<"), GTE(">="), LTE("<="), NE("!="),
    CONTAINS("contains"), STARTSWITH("startswith"), ENDSWITH("endswith"),
    NOT("not"), NCONTAINS("!contains"), NSTARTSWITH("!startswith");

    private final String sym;
    Operator(String s){ this.sym = s; }
    public String sym(){ return sym; }

    public static Operator parse(String s){
        String x=s.trim().toLowerCase();
        for(Operator o:values()) if(o.sym.equalsIgnoreCase(x)) return o;
        return EQ;
    }

    public Material icon(){
        return switch (this) {
            case GT, GTE -> Material.PISTON;
            case LT, LTE -> Material.STICKY_PISTON;
            case EQ -> Material.COMPARATOR;
            case NE -> Material.REPEATER;
            case CONTAINS -> Material.BOOKSHELF;
            case NCONTAINS -> Material.BARRIER;
            case STARTSWITH -> Material.FEATHER;
            case NSTARTSWITH -> Material.PHANTOM_MEMBRANE;
            case ENDSWITH -> Material.PAPER;
            case NOT -> Material.STRUCTURE_VOID;
        };
    }
}
