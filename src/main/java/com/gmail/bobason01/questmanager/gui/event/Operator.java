package com.gmail.bobason01.questmanager.gui.event;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Operator
 * - 퀘스트 조건 비교용 연산자
 * - label() : 내부 기호 문자열
 * - sym() : 표시용 기호
 * - icon() : GUI 표시용 아이템
 */
public enum Operator {
    EQ("=", "같음", Material.GREEN_CONCRETE),
    NE("!=", "다름", Material.RED_CONCRETE),
    GT(">", "초과", Material.LIME_CONCRETE),
    LT("<", "미만", Material.YELLOW_CONCRETE),
    GE(">=", "이상", Material.LIGHT_BLUE_CONCRETE),
    LE("<=", "이하", Material.CYAN_CONCRETE),
    CONTAINS("contains", "포함", Material.BOOK),
    STARTS_WITH("startswith", "시작함", Material.BOOKSHELF),
    ENDS_WITH("endswith", "끝남", Material.LECTERN),
    NOT_CONTAINS("!contains", "포함 안함", Material.BARRIER),
    NOT_STARTS_WITH("!startswith", "시작 안함", Material.BARRIER);

    private final String label;
    private final String desc;
    private final Material mat;

    Operator(String label, String desc, Material mat) {
        this.label = label;
        this.desc = desc;
        this.mat = mat;
    }

    /** 내부 문자열 */
    public String label() { return label; }

    /** 한글/설명 이름 */
    public String desc() { return desc; }

    /** 표시용 기호 (sym) */
    public String sym() { return label; }

    /** 다음 연산자 순환 */
    public Operator next() {
        int o = this.ordinal();
        Operator[] arr = values();
        return arr[(o + 1) % arr.length];
    }

    /** GUI에서 사용할 아이콘 생성 */
    public ItemStack icon() {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName("§f" + label + " §7(" + desc + ")");
        it.setItemMeta(im);
        return it;
    }

    /** 문자열에서 찾기 (안전) */
    public static Operator from(String s) {
        if (s == null || s.isEmpty()) return EQ;
        for (Operator op : values()) {
            if (op.label.equalsIgnoreCase(s) || op.name().equalsIgnoreCase(s)) return op;
        }
        return EQ;
    }
}
