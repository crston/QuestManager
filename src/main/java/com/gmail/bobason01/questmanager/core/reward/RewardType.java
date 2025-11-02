package com.gmail.bobason01.questmanager.core.reward;

/**
 * RewardType
 * 퀘스트 보상 유형 정의
 * - MONEY: Vault 화폐 지급
 * - EXP: 경험치 지급
 * - ITEM: 아이템 지급
 * - COMMAND: 명령어 실행
 * - MESSAGE: 메시지 출력
 * - IAITEM: ItemsAdder 아이템 지급
 */
public enum RewardType {
    MONEY,
    EXP,
    ITEM,
    COMMAND,
    MESSAGE,
    IAITEM;

    public static RewardType from(String name) {
        try {
            return RewardType.valueOf(name.trim().toUpperCase());
        } catch (Exception e) {
            return MESSAGE;
        }
    }
}
