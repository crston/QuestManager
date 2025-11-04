package com.gmail.bobason01.questmanager.messages;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Messages
 * - 단일 messages.yml 기반 메시지 관리 시스템
 * - 다국어 지원 제거, 단일 파일 로드 방식
 * - 색상 코드(& → §) 및 플레이스홀더 처리 포함
 * - 스레드 안전(thread-safe)
 */
public final class Messages {

    private final Plugin plugin;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final File messageFile;
    private volatile boolean loaded = false;

    public Messages(Plugin plugin) {
        this.plugin = plugin;
        this.messageFile = new File(plugin.getDataFolder(), "messages.yml");
        loadMessages();
    }

    /**
     * messages.yml 파일 로드
     */
    public synchronized void loadMessages() {
        try {
            if (!messageFile.exists()) {
                plugin.saveResource("messages.yml", false);
                plugin.getLogger().info("[Messages] Default messages.yml created.");
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(messageFile);
            cache.clear();
            for (String key : yaml.getKeys(true)) {
                if (yaml.isString(key)) {
                    String value = ChatColor.translateAlternateColorCodes('&', yaml.getString(key, ""));
                    cache.put(key, value);
                }
            }
            loaded = true;
            plugin.getLogger().info("[Messages] Loaded messages.yml (" + cache.size() + " entries)");
        } catch (Exception e) {
            plugin.getLogger().severe("[Messages] Failed to load messages.yml: " + e.getMessage());
        }
    }

    /**
     * 메시지 가져오기
     */
    public String get(String key) {
        return cache.getOrDefault(key, "§c[Missing message: " + key + "]");
    }

    /**
     * 플레이스홀더 치환
     */
    private String applyPlaceholders(String msg, Map<String, String> placeholders) {
        if (msg == null || placeholders == null || placeholders.isEmpty()) return msg;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            msg = msg.replace("%" + e.getKey() + "%", e.getValue());
        }
        return msg;
    }

    /**
     * 단순 메시지 전송
     */
    public void send(CommandSender sender, String key) {
        if (!loaded) loadMessages();
        sender.sendMessage(get(key));
    }

    /**
     * 플레이스홀더 포함 메시지 전송
     */
    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        if (!loaded) loadMessages();
        String msg = applyPlaceholders(get(key), placeholders);
        sender.sendMessage(msg);
    }

    /**
     * value 하나만 전달할 때 간편 버전
     */
    public void send(CommandSender sender, String key, String value) {
        send(sender, key, Map.of("value", value));
    }

    /**
     * 브로드캐스트
     */
    public void broadcast(String key) {
        if (!loaded) loadMessages();
        String msg = get(key);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(msg);
        }
    }

    /**
     * messages.yml 다시 저장
     */
    public void save() {
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, String> e : cache.entrySet()) {
                yaml.set(e.getKey(), e.getValue());
            }
            yaml.save(messageFile);
        } catch (IOException e) {
            plugin.getLogger().warning("[Messages] Failed to save messages.yml: " + e.getMessage());
        }
    }

    /**
     * /questmanager reload 시 호출
     */
    public void reload() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::loadMessages);
    }
}
