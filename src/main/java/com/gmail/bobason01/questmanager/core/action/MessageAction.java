package com.gmail.bobason01.questmanager.core.action;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

public class MessageAction extends Action {
    private final String message;
    private final String type;

    public MessageAction(String id, String message, String type) {
        super(id);
        this.message = message;
        this.type = type;
    }

    @Override
    public void execute(Player player) {
        String msg = message.replace("%player_name%", player.getName());
        switch (type.toLowerCase()) {
            case "actionbar" -> player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
            case "title" -> player.sendTitle(msg, "", 10, 70, 20);
            case "subtitle" -> player.sendTitle("", msg, 10, 70, 20);
            default -> player.sendMessage(msg);
        }
    }

    @Override
    public String toString() {
        return "MessageAction{message='" + message + "', type='" + type + "'}";
    }
}
