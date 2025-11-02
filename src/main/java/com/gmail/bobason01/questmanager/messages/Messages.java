package com.gmail.bobason01.questmanager.messages;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Messages {
    private final QuestManagerPlugin plugin;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public Messages(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File f = new File(plugin.getDataFolder(), "messages.yml");
        if (!f.exists()) plugin.saveResource("messages.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        cache.clear();
        for (String key : y.getKeys(true)) {
            if (!y.isConfigurationSection(key)) {
                cache.put(key, y.getString(key, key).replace('&', '§'));
            }
        }
    }

    public String get(String key, Object... args) {
        String msg = cache.getOrDefault(key, key);
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                msg = msg.replace("{" + i + "}", String.valueOf(args[i]));
            }
        }
        return msg;
    }

    // Player 전용 오버로드
    public String get(Player player, String key, Object... args) {
        return get(key, args);
    }

    // 명령어 발신자에게 메시지 전송
    public void send(CommandSender sender, String key, Object... args) {
        sender.sendMessage(get(key, args));
    }
}
