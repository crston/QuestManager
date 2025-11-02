package com.gmail.bobason01.questmanager.managers;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MessageManager
 * 메시지 및 GUI 문구 포맷 전담
 * - messages.yml 로드
 * - 색상 코드 변환 (& → §)
 * - %placeholder% 치환 지원
 * - 리스트/단일 문장 자동 처리
 * - 다중 인자 오버로드 및 안전 전송 지원
 */
public final class MessageManager {

    private final YamlConfiguration cfg;
    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");

    public MessageManager(YamlConfiguration cfg) {
        this.cfg = cfg;
    }

    public String get(String path) {
        return ChatColor.translateAlternateColorCodes('&',
                cfg.getString(path, "§c<Missing: " + path + ">"));
    }

    public List<String> list(String path) {
        List<String> lines = cfg.getStringList(path);
        if (lines.isEmpty()) {
            String s = cfg.getString(path, null);
            if (s != null) lines = Collections.singletonList(s);
        }
        List<String> result = new ArrayList<>(lines.size());
        for (String s : lines)
            result.add(ChatColor.translateAlternateColorCodes('&', s));
        return result;
    }

    public String format(String path, Object... args) {
        String msg = get(path);
        if (args == null || args.length == 0) return msg;
        for (int i = 0; i + 1 < args.length; i += 2) {
            msg = msg.replace("%" + args[i] + "%", String.valueOf(args[i + 1]));
        }
        return msg;
    }

    public String replacePlaceholders(String text, Map<String, Object> vars) {
        if (text == null) return "";
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String key = m.group(1);
            Object val = vars.getOrDefault(key, "%" + key + "%");
            m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(val)));
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    // --- CommandSender 호환 오버로드 ---
    public void send(CommandSender sender, String path) {
        String msg = get(path);
        if (msg == null || msg.isBlank()) return;
        sender.sendMessage(msg);
    }

    public void send(CommandSender sender, String path, Object... args) {
        String msg = format(path, args);
        if (msg == null || msg.isBlank()) return;
        sender.sendMessage(msg);
    }

    // --- Player 전용 오버로드 ---
    public void send(Player p, String path) {
        if (p == null || !p.isOnline()) return;
        String msg = get(path);
        if (msg == null || msg.isBlank()) return;
        p.sendMessage(msg);
    }

    public void send(Player p, String path, Object... args) {
        if (p == null || !p.isOnline()) return;
        String msg = format(path, args);
        if (msg == null || msg.isBlank()) return;
        p.sendMessage(msg);
    }
}
