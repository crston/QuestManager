package com.gmail.bobason01.questmanager.leaderboard;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WeeklyLeaderboard
 * - 주간 퀘스트 포인트 랭킹 관리
 * - 서버 재시작 간 데이터 유지 필요 시 별도 파일 저장 연동 가능
 */
public final class WeeklyLeaderboard {

    private final Map<UUID, Integer> points = new ConcurrentHashMap<>();

    /** 포인트 추가 */
    public void add(UUID playerId, int amount) {
        points.merge(playerId, amount, Integer::sum);
    }

    /** 포인트 가져오기 */
    public int get(UUID playerId) {
        return points.getOrDefault(playerId, 0);
    }

    /** 상위 n명 랭킹 반환 */
    public List<Map.Entry<UUID, Integer>> getTop(int limit) {
        return points.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .toList();
    }

    /** 주간 초기화 */
    public void reset() {
        points.clear();
    }
}
