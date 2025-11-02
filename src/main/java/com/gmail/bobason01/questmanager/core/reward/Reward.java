package com.gmail.bobason01.questmanager.core.reward;

public final class Reward {
    private final String raw;
    private Reward(String raw){ this.raw = raw; }
    public static Reward parse(String s){ return new Reward(s==null?"":s); }
    public String raw(){ return raw; }
    @Override public String toString(){ return raw; }
}
