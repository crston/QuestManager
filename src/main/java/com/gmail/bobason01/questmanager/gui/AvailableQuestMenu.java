package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class AvailableQuestMenu {

    private static final int SIZE = 54;
    private static final int PREV_SLOT = 45;
    private static final int BACK_SLOT = 49;
    private static final int NEXT_SLOT = 53;

    private static final int[] CONTENT_SLOTS = {
            10,11,12,13,14,15,16,
            19,20,21,22,23,24,25,
            28,29,30,31,32,33,34,
            37,38,39,40,41,42,43
    };
    private static final int PAGE_CAPACITY = CONTENT_SLOTS.length;

    private final QuestManagerPlugin plugin;

    private final Map<UUID, Integer> pageCache = new ConcurrentHashMap<>();
    private final Map<UUID, List<QuestDefinition>> listCache = new ConcurrentHashMap<>();

    private static volatile Method isPublicMethod;
    private static volatile boolean isPublicChecked = false;

    public AvailableQuestMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, int page) {
        pageCache.put(p.getUniqueId(), Math.max(0, page));
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<QuestDefinition> list = loadAvailableFast(p);
            listCache.put(p.getUniqueId(), list);
            Bukkit.getScheduler().runTask(plugin, () -> render(p, list, pageCache.getOrDefault(p.getUniqueId(), 0)));
        });
    }

    public void click(Player p, int slot) {
        Inventory top = p.getOpenInventory().getTopInventory();
        GuiHolder holder = GuiHolder.of(top.getHolder());
        if (holder == null) return;
        String type = holder.getType();
        if (!type.startsWith("AVAILABLE")) return;

        int page = pageCache.getOrDefault(p.getUniqueId(), 0);

        if (slot == PREV_SLOT) { if (page > 0) open(p, page - 1); return; }
        if (slot == NEXT_SLOT) { open(p, page + 1); return; }
        if (slot == BACK_SLOT) { plugin.gui().openMain(p); return; }

        int index = indexFromSlot(slot);
        if (index < 0) return;

        List<QuestDefinition> list = listCache.get(p.getUniqueId());
        if (list == null) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                List<QuestDefinition> l = loadAvailableFast(p);
                listCache.put(p.getUniqueId(), l);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, page));
            });
            return;
        }

        int absolute = page * PAGE_CAPACITY + index;
        if (absolute < 0 || absolute >= list.size()) return;

        QuestDefinition def = list.get(absolute);
        plugin.gui().questDetail().open(p, def.getId());
    }

    private List<QuestDefinition> loadAvailableFast(Player p) {
        Collection<QuestDefinition> all = plugin.core().all();
        List<QuestDefinition> out = new ArrayList<>(Math.max(16, all.size()));

        UUID uid = p.getUniqueId();
        boolean hasIsPublic = ensureIsPublicMethod(all);

        for (QuestDefinition q : all) {
            if (hasIsPublic && !safeIsPublic(q)) continue;
            QuestProgress prog = plugin.progress().getOrCreate(uid, q.getId());
            if (!prog.isActive() && !prog.isCompleted()) out.add(q);
        }

        out.sort((a, b) -> {
            int n = safe(a.getName()).compareToIgnoreCase(safe(b.getName()));
            return n != 0 ? n : a.getId().compareToIgnoreCase(b.getId());
        });

        return out;
    }

    private void render(Player p, List<QuestDefinition> list, int page) {
        int totalPages = Math.max(1, (int) Math.ceil(list.size() / (double) PAGE_CAPACITY));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));
        pageCache.put(p.getUniqueId(), clampedPage);

        String title = "§a공개 퀘스트 §7(" + (clampedPage + 1) + "/" + totalPages + ")";
        GuiHolder holder = new GuiHolder("AVAILABLE:" + clampedPage);
        Inventory inv = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inv);

        try { plugin.gui().fill(inv, plugin.gui().getStatic("decor.disabled")); }
        catch (Throwable ignored) {}

        int start = clampedPage * PAGE_CAPACITY;
        int end = Math.min(start + PAGE_CAPACITY, list.size());
        int pos = 0;
        for (int i = start; i < end; i++) {
            int slot = CONTENT_SLOTS[pos++];
            inv.setItem(slot, buildIcon(list.get(i)));
        }

        inv.setItem(PREV_SLOT, nav(Material.ARROW, "§c◀ 이전 페이지"));
        inv.setItem(BACK_SLOT, nav(Material.PAPER, "§b돌아가기"));
        inv.setItem(NEXT_SLOT, nav(Material.ARROW, "§a다음 페이지 ▶"));

        try { plugin.sound().play(p, "open"); } catch (Throwable ignored) {}
        p.openInventory(inv);
    }

    private ItemStack buildIcon(QuestDefinition def) {
        Material mat = def.getIcon() == null ? Material.BOOK : def.getIcon();
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a" + safe(def.getName()));
        List<String> lore = new ArrayList<>(8 + def.getLore().size());
        lore.add("§7ID: §f" + def.getId());
        for (String line : def.getLore()) lore.add("§7" + line);
        lore.add("");
        lore.add("§e좌클릭: 상세 보기");
        int cmd = def.getCustomModelData();
        if (cmd > 0) meta.setCustomModelData(cmd);
        meta.addItemFlags(ItemFlag.values());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack nav(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }

    private int indexFromSlot(int slot) {
        int lo = 0, hi = CONTENT_SLOTS.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int s = CONTENT_SLOTS[mid];
            if (s == slot) return mid;
            if (s < slot) lo = mid + 1; else hi = mid - 1;
        }
        return -1;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private boolean ensureIsPublicMethod(Collection<QuestDefinition> all) {
        if (isPublicChecked) return isPublicMethod != null;
        synchronized (AvailableQuestMenu.class) {
            if (isPublicChecked) return isPublicMethod != null;
            Method m = null;
            try {
                QuestDefinition any = all.isEmpty() ? null : all.iterator().next();
                if (any != null) {
                    m = any.getClass().getMethod("isPublic");
                    if (!m.getReturnType().equals(boolean.class) && !m.getReturnType().equals(Boolean.class)) {
                        m = null;
                    }
                }
            } catch (Throwable ignored) {}
            isPublicMethod = m;
            isPublicChecked = true;
            return m != null;
        }
    }

    private boolean safeIsPublic(QuestDefinition def) {
        Method m = isPublicMethod;
        if (m == null) return true;
        try {
            Object r = m.invoke(def);
            return r instanceof Boolean ? (Boolean) r : true;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
