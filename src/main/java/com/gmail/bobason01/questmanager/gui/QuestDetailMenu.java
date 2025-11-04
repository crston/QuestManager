package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class QuestDetailMenu {

    private final QuestManagerPlugin plugin;

    public QuestDetailMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) {
            p.sendMessage("§c해당 퀘스트를 찾을 수 없습니다: " + questId);
            return;
        }

        Inventory inv = Bukkit.createInventory(new GuiHolder("QUEST_DETAIL:" + questId), 54, "§e퀘스트 상세 - " + def.getName());
        try { plugin.gui().fill(inv, plugin.gui().glass(true)); } catch (Throwable ignored) {}

        ItemStack info = new ItemStack(def.getIcon() == null ? Material.BOOK : def.getIcon());
        ItemMeta meta = info.getItemMeta();
        meta.setDisplayName("§a" + def.getName());
        List<String> lore = new ArrayList<>(def.getLore());
        lore.add(" ");
        lore.add("§7ID: §f" + def.getId());
        lore.add("§e좌클릭: 퀘스트 시작");
        info.setItemMeta(meta);
        inv.setItem(13, info);

        inv.setItem(21, plugin.gui().icon(Material.LIME_CONCRETE, "§a시작", null));
        inv.setItem(22, plugin.gui().icon(Material.RED_CONCRETE, "§c취소", null));
        inv.setItem(23, plugin.gui().icon(Material.GOLD_INGOT, "§6보상", null));
        inv.setItem(49, plugin.gui().icon(Material.BARRIER, "§f돌아가기", null));
        inv.setItem(8, plugin.gui().icon(Material.HOPPER, "§f정렬", List.of("§7상단 우측 토글")));

        plugin.sound().play(p, "open");
        p.openInventory(inv);
    }
}
