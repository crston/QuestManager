package com.gmail.bobason01.questmanager.core.variable;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * VariableManager
 * 플레이어별 혹은 전역 변수 관리 매니저
 * - 퀘스트 조건이나 PAPI에서 사용 가능
 * - %var_name% 형태로 치환
 */
public final class VariableManager {

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Map<String, Object>> playerVars = new ConcurrentHashMap<>();
    private final Map<String, Object> globalVars = new ConcurrentHashMap<>();

    public VariableManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    // ===================== 기본 변수 조작 ======================

    public void setPlayerVariable(UUID playerId, String key, Object value) {
        playerVars.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(key.toLowerCase(), value);
    }

    public Object getPlayerVariable(UUID playerId, String key) {
        Map<String, Object> map = playerVars.get(playerId);
        if (map == null) return null;
        return map.get(key.toLowerCase());
    }

    public void removePlayerVariable(UUID playerId, String key) {
        Map<String, Object> map = playerVars.get(playerId);
        if (map != null) map.remove(key.toLowerCase());
    }

    public void clearPlayer(UUID playerId) {
        playerVars.remove(playerId);
    }

    public void setGlobalVariable(String key, Object value) {
        globalVars.put(key.toLowerCase(), value);
    }

    public Object getGlobalVariable(String key) {
        return globalVars.get(key.toLowerCase());
    }

    public void removeGlobalVariable(String key) {
        globalVars.remove(key.toLowerCase());
    }

    public void clearAll() {
        playerVars.clear();
        globalVars.clear();
    }

    // ===================== 문자열 치환 ======================

    public String replaceVariables(Player player, String input) {
        if (input == null || input.isEmpty()) return input;
        String result = input;

        Map<String, Object> map = playerVars.get(player.getUniqueId());
        if (map != null) {
            for (Map.Entry<String, Object> e : map.entrySet()) {
                String key = "%" + e.getKey() + "%";
                result = result.replace(key, String.valueOf(e.getValue()));
            }
        }

        for (Map.Entry<String, Object> e : globalVars.entrySet()) {
            String key = "%" + e.getKey() + "%";
            result = result.replace(key, String.valueOf(e.getValue()));
        }

        return result;
    }

    // ===================== Static 헬퍼 메서드 ======================

    /**
     * ActionExecutor 등에서 직접 호출 가능하도록 하는 헬퍼 메서드들
     * ex) "money|100" 또는 "score|5" 형태 지원
     */
    public static void set(Player player, String data) {
        QuestManagerPlugin plugin = QuestManagerPlugin.getInstance();
        VariableManager vm = plugin.variables();

        String[] split = data.split("\\|", 2);
        String key = split[0].trim();
        String value = split.length > 1 ? split[1].trim() : "0";
        vm.setPlayerVariable(player.getUniqueId(), key, parse(value));
    }

    public static void add(Player player, String data) {
        QuestManagerPlugin plugin = QuestManagerPlugin.getInstance();
        VariableManager vm = plugin.variables();

        String[] split = data.split("\\|", 2);
        String key = split[0].trim();
        double addVal = parseDouble(split.length > 1 ? split[1] : "0");
        Object current = vm.getPlayerVariable(player.getUniqueId(), key);
        double base = current instanceof Number ? ((Number) current).doubleValue() : 0;
        vm.setPlayerVariable(player.getUniqueId(), key, base + addVal);
    }

    public static void subtract(Player player, String data) {
        QuestManagerPlugin plugin = QuestManagerPlugin.getInstance();
        VariableManager vm = plugin.variables();

        String[] split = data.split("\\|", 2);
        String key = split[0].trim();
        double subVal = parseDouble(split.length > 1 ? split[1] : "0");
        Object current = vm.getPlayerVariable(player.getUniqueId(), key);
        double base = current instanceof Number ? ((Number) current).doubleValue() : 0;
        vm.setPlayerVariable(player.getUniqueId(), key, base - subVal);
    }

    public static void math(Player player, String data) {
        QuestManagerPlugin plugin = QuestManagerPlugin.getInstance();
        VariableManager vm = plugin.variables();

        // 예시: "score|*2"  → 현재 값 * 2
        String[] split = data.split("\\|", 2);
        if (split.length < 2) return;
        String key = split[0].trim();
        String expr = split[1].trim();

        Object current = vm.getPlayerVariable(player.getUniqueId(), key);
        double base = current instanceof Number ? ((Number) current).doubleValue() : 0;

        if (expr.startsWith("*")) base *= parseDouble(expr.substring(1));
        else if (expr.startsWith("/")) base /= parseDouble(expr.substring(1));
        else if (expr.startsWith("+")) base += parseDouble(expr.substring(1));
        else if (expr.startsWith("-")) base -= parseDouble(expr.substring(1));
        else base = parseDouble(expr);

        vm.setPlayerVariable(player.getUniqueId(), key, base);
    }

    private static Object parse(String v) {
        try {
            if (v.contains(".")) return Double.parseDouble(v);
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return v;
        }
    }

    private static double parseDouble(String v) {
        try { return Double.parseDouble(v.trim()); }
        catch (Exception e) { return 0.0; }
    }
}
