package com.gmail.bobason01.questmanager.gui.stageedit;

import java.util.Objects;

public final class Condition {
    public String key;
    public String op;
    public String value;
    public Condition() {}
    public Condition(String k,String o,String v){ key=k; op=o; value=v; }
    @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof Condition c)) return false; return Objects.equals(key,c.key)&&Objects.equals(op,c.op)&&Objects.equals(value,c.value); }
    @Override public int hashCode(){ return Objects.hash(key,op,value); }
    @Override public String toString(){ return key+" "+op+" "+value; }
}
