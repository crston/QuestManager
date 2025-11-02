package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class GuiUtil {

    public static ItemStack fromSection(ConfigurationSection sec) {
        Material mat = Material.matchMaterial(sec.getString("material", "GRAY_STAINED_GLASS_PANE"));
        ItemStack item = new ItemStack(mat != null ? mat : Material.STONE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(sec.getString("name", "§fItem").replace('&', '§'));
        meta.setLore(sec.getStringList("lore").stream().map(l -> l.replace('&', '§')).toList());
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack questItem(QuestDefinition def) {
        ItemStack i = new ItemStack(Material.BOOK);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName("§a" + def.getDisplayName());
        m.setLore(def.getLore().stream().map(s -> "§7" + s).toList());
        i.setItemMeta(m);
        return i;
    }

    /** 간단한 기본 아이콘 생성 (간단 장식용) */
    public static ItemStack simpleIcon(Material mat, String name, List<String> lore) {
        ItemStack i = new ItemStack(mat);
        ItemMeta m = i.getItemMeta();
        if (name != null) m.setDisplayName(name.replace('&', '§'));
        if (lore != null && !lore.isEmpty())
            m.setLore(lore.stream().map(s -> s.replace('&', '§')).toList());
        i.setItemMeta(m);
        return i;
    }
}
