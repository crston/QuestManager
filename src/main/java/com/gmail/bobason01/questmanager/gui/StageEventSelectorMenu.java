package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class StageEventSelectorMenu implements Listener {

    private final QuestManagerPlugin plugin;
    private final List<String> events = List.of(
            "NONE","BLOCK_BREAK","BLOCK_PLACE","KILL_MOB","INTERACT","FISH","CRAFT","CUSTOM"
    );

    public StageEventSelectorMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId) {
        open(p, questId, 0);
    }

    public void open(Player p, String questId, int page) {
        Inventory inv = Bukkit.createInventory(new GuiHolder("EVT_SEL:" + questId + ":" + page), 54, "Event Select");
        ((GuiHolder)inv.getHolder()).setInventory(inv);
        fill(inv);

        inv.setItem(49, icon(Material.OAK_SIGN, "Search", List.of("Click to enter text")));
        inv.setItem(45, icon(Material.ARROW, "Prev", null));
        inv.setItem(53, icon(Material.ARROW, "Next", null));
        inv.setItem(47, plugin.gui().staticItem("back"));

        String q = getSearch(p);
        List<String> base = q == null || q.isBlank() ? events : plugin.gui().searchEvents(events, q);
        int start = page * 28;
        int end = Math.min(start + 28, base.size());
        int[] grid = new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};

        int i = 0;
        for (int idx = start; idx < end; idx++) {
            String name = base.get(idx);
            inv.setItem(grid[i++], icon(Material.BOOK, name, List.of("Click to use this event")));
        }

        plugin.gui().putSession(p, "evt_qid", questId);
        plugin.gui().putSession(p, "evt_page", page);
        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    public void open(Player p, String questId, String stageId) {
        plugin.gui().putSession(p, "evt_target_stage", stageId);
        open(p, questId, 0);
    }

    public void click(Player p, String questId, String stageId, int slot, ClickType type, Inventory inv) {
        if (!(inv.getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("EVT_SEL:")) return;

        String[] sp = gh.id().split(":");
        if (sp.length < 3) return;
        int page = parseIntSafe(sp[2], 0);

        if (slot == 47) { Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, questId)); return; }
        if (slot == 45) { open(p, questId, Math.max(0, page - 1)); plugin.gui().sound(p, "page"); return; }
        if (slot == 53) { open(p, questId, page + 1); plugin.gui().sound(p, "page"); return; }
        if (slot == 49) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "Search text", (pp, text) -> {
                plugin.gui().putSession(pp, "evt_search", text == null ? "" : text.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, questId, 0));
            });
            return;
        }

        ItemStack it = inv.getItem(slot);
        if (it == null || !it.hasItemMeta()) return;
        String name = ChatColor.stripColor(it.getItemMeta().getDisplayName());
        if (name == null || name.isBlank()) return;

        String target = stageId != null ? stageId : String.valueOf(plugin.gui().getSession(p, "evt_target_stage"));
        if (target == null) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "Stage index to apply", (pp, text) -> {
                applyEventToStage(pp, questId, name, text);
                Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(pp, questId));
            });
            return;
        }
        applyEventToStage(p, questId, name, target);
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, questId));
    }

    private void applyEventToStage(Player p, String qid, String eventName, String idxText) {
        try {
            int idx = Integer.parseInt(idxText.trim());
            var def = plugin.repo().get(qid);
            if (def != null) {
                var stageId = "stage" + idx;
                var s = def.getStage(stageId);
                if (s == null) {
                    s = new com.gmail.bobason01.questmanager.core.quest.QuestStage(stageId);
                    def.getStages().put(stageId, s);
                }
                s.setEvent(eventName.toUpperCase(Locale.ROOT));
                plugin.repo().save(def);
                p.sendMessage("§a[" + qid + "]의 " + stageId + " 이벤트가 " + eventName + "으로 설정되었습니다.");
            }
        } catch (Exception ex) {
            p.sendMessage("§c이벤트 적용 실패: " + ex.getMessage());
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("EVT_SEL:")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        String[] sp = gh.id().split(":");
        String qid = sp.length >= 2 ? sp[1] : "";
        click(p, qid, String.valueOf(plugin.gui().getSession(p, "evt_target_stage")), e.getRawSlot(), e.getClick(), e.getInventory());
    }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("EVT_SEL:")) return;
        e.setCancelled(true);
    }

    private String getSearch(Player p) {
        Object o = plugin.gui().getSession(p, "evt_search");
        return o == null ? "" : o.toString();
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta(); im.setDisplayName(" "); f.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, f);
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m == null ? Material.BOOK : m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    private int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }
}
