package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * ChatInputManager
 * - GUI와 채팅 입력을 연동하는 통합 관리자
 * - /cancel 로 입력 취소 가능
 * - 완전 비동기/스레드 안전 설계
 * - 구버전 호환 메서드(request, peek, poll 등) 지원
 */
public final class ChatInputManager {

    /** 전역 싱글턴 인스턴스 */
    private static ChatInputManager instance;

    /** 메인 플러그인 참조 */
    private final QuestManagerPlugin plugin;

    /** 플레이어별 입력 대기 상태 캐시 */
    private final Map<UUID, ChatWait> waiters = new ConcurrentHashMap<>();

    /** 내부 구조체 */
    public static final class ChatWait {
        public final String key;
        public final Consumer<String> onInput;
        public final Runnable onCancel;
        public ChatWait(String key, Consumer<String> onInput, Runnable onCancel) {
            this.key = key;
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }

    private ChatInputManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        instance = this;
    }

    /** onEnable 에서 반드시 호출 */
    public static void init(QuestManagerPlugin plugin) {
        if (instance == null) new ChatInputManager(plugin);
    }

    public static ChatInputManager getInstance() {
        return instance;
    }

    // ===== 최신 구조 =====

    /** 채팅 입력 대기 등록 */
    public void await(Player p, String key, Consumer<String> callback) {
        if (p == null || !p.isOnline() || callback == null) return;
        UUID id = p.getUniqueId();
        waiters.put(id, new ChatWait(key, callback, null));
        p.sendMessage("§7[§bQuestManager§7] §f채팅 입력 모드가 시작되었습니다.");
        p.sendMessage("§8입력 후 Enter 를 누르세요. §7(/cancel 로 취소)");
    }

    /** 취소 */
    public void cancel(Player p) {
        if (p == null) return;
        ChatWait w = waiters.remove(p.getUniqueId());
        if (w != null && w.onCancel != null)
            Bukkit.getScheduler().runTask(plugin, w.onCancel);
    }

    /** 전체 초기화 (onDisable 시) */
    public void clearAll() { waiters.clear(); }

    /** 플레이어 입력 상태 확인 */
    public ChatWait peek(UUID id) { return waiters.get(id); }

    /** 입력 제거 후 반환 */
    public ChatWait poll(UUID id) { return waiters.remove(id); }

    /** 플레이어 입력 취소 정적 접근자 */
    public static void cancelFor(Player p) {
        if (instance != null) instance.cancel(p);
    }

    // ====== 구버전 호환용 static request() ======

    /**
     * ChatInputManager.request(player, key, onInput, onCancel)
     * -> 옛 버전 GUI에서 사용하는 호환용 래퍼
     */
    public static void request(Player p, String key, Consumer<String> onInput, Runnable onCancel) {
        if (instance == null || p == null) return;
        UUID id = p.getUniqueId();
        instance.waiters.put(id, new ChatWait(key, onInput, onCancel));
        p.sendMessage("§7[§bQuestManager§7] §f입력 모드가 시작되었습니다.");
        p.sendMessage("§8입력 후 Enter 를 누르세요. §7(/cancel 로 취소)");
    }

    /** 입력 처리 (AsyncPlayerChatEvent에서 호출됨) */
    public static boolean handleChat(Player p, String msg) {
        if (p == null || instance == null) return false;
        UUID id = p.getUniqueId();

        // 취소 입력은 먼저 확인
        if ("/cancel".equalsIgnoreCase(msg)) {
            ChatWait wait = instance.waiters.remove(id);
            if (wait == null) return false; // 대기중이 아닐 때는 일반 채팅
            Bukkit.getScheduler().runTask(instance.plugin, () -> {
                p.sendMessage("§7[§bQuestManager§7] §c입력이 취소되었습니다.");
                if (wait.onCancel != null) wait.onCancel.run();
            });
            return true;
        }

        ChatWait wait = instance.waiters.remove(id);
        if (wait == null) return false;

        Bukkit.getScheduler().runTask(instance.plugin, () -> {
            try {
                if (wait.onInput != null) wait.onInput.accept(msg);
            } catch (Throwable t) {
                instance.plugin.getLogger().warning("[ChatInputManager] 입력 처리 중 오류: " + t.getMessage());
            }
        });
        return true;
    }
}
