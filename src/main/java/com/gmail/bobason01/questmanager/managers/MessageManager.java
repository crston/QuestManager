package com.gmail.bobason01.questmanager.managers;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class MessageManager {
    private final QuestManagerPlugin plugin;
    private final Map<String, Map<String, String>> localeCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> playerLocale = new ConcurrentHashMap<>();
    private String defaultLocale = "ko";

    public MessageManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        loadAll();
    }

    /** 모든 언어 파일 로드 (lang/*.yml) */
    public void loadAll() {
        localeCache.clear();
        File langFolder = new File(plugin.getDataFolder(), "lang");
        if (!langFolder.exists()) langFolder.mkdirs();

        // 기본 ko.yml 자동 생성
        File defaultFile = new File(langFolder, "ko.yml");
        if (!defaultFile.exists()) plugin.saveResource("lang/ko.yml", false);

        // 모든 yml 파일 로드
        File[] files = langFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            try {
                String locale = file.getName().replace(".yml", "").toLowerCase(Locale.ROOT);
                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
                Map<String, String> map = new HashMap<>();
                for (String key : cfg.getKeys(true)) {
                    if (!cfg.isString(key)) continue;
                    map.put(key.toLowerCase(Locale.ROOT), cfg.getString(key));
                }
                localeCache.put(locale, Collections.unmodifiableMap(map));
                Bukkit.getLogger().info("[QuestManager] 언어 파일 로드됨: " + locale + " (" + map.size() + " lines)");
            } catch (Exception e) {
                Bukkit.getLogger().warning("[QuestManager] 언어 파일 로드 실패: " + file.getName());
                e.printStackTrace();
            }
        }
    }

    /** 메시지 반환 */
    public String get(Player player, String key, Object... args) {
        String locale = playerLocale.getOrDefault(player.getUniqueId(), defaultLocale);
        return format(locale, key, args);
    }

    /** 메시지 반환 (플레이어 없이) */
    public String get(String key, Object... args) {
        return format(defaultLocale, key, args);
    }

    /** 플레이어 언어 설정 */
    public void setLocale(Player player, String locale) {
        playerLocale.put(player.getUniqueId(), locale.toLowerCase(Locale.ROOT));
    }

    /** 플레이어 언어 조회 */
    public String getLocale(Player player) {
        return playerLocale.getOrDefault(player.getUniqueId(), defaultLocale);
    }

    /** 언어 목록 */
    public Set<String> getAvailableLocales() {
        return localeCache.keySet();
    }

    /** 내부 포맷 함수 */
    public String format(String locale, String key, Object... args) {
        Map<String, String> map = localeCache.getOrDefault(locale, localeCache.get(defaultLocale));
        String msg = map != null ? map.getOrDefault(key.toLowerCase(Locale.ROOT), key) : key;
        if (msg == null) return key;
        msg = msg.replace("&", "§");
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                msg = msg.replace("{" + i + "}", String.valueOf(args[i]));
            }
        }
        return msg;
    }

    /** 플레이어 접속 시 기본 언어 부여 */
    public void initPlayer(Player player) {
        playerLocale.putIfAbsent(player.getUniqueId(), defaultLocale);
    }

    /** 서버 종료 시 언어 캐시 정리 */
    public void clear() {
        playerLocale.clear();
        localeCache.clear();
    }
}
