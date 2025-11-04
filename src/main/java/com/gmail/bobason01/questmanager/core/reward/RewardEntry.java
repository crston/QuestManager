package com.gmail.bobason01.questmanager.core.reward;

/**
 * RewardEntry
 * - 보상 단위 (아이템, 경험치, 화폐, 명령어 등)
 */
public final class RewardEntry {

    private RewardType type;
    private String value; // 명령어, 아이템 이름, 커스텀 데이터 등
    private int amount;

    public RewardEntry(RewardType type, String value, int amount) {
        this.type = type;
        this.value = value;
        this.amount = amount;
    }

    public RewardType getType() {
        return type;
    }

    public void setType(RewardType type) {
        this.type = type;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    @Override
    public String toString() {
        return "RewardEntry{" +
                "type=" + type +
                ", value='" + value + '\'' +
                ", amount=" + amount +
                '}';
    }
}
