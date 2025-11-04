package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * AnvilInput
 * Text input using anvil UI with full fallback logic
 * - Works on Spigot and Paper
 * - No NMS dependency for basic flow
 * - Tries to read rename text via reflection when available
 * - Provides confirm and cancel flow
 */
public final class AnvilInput implements Listener {

    private static volatile AnvilInput instance;

    private final QuestManagerPlugin plugin;
    private final Map<UUID, Pending> pendings = new ConcurrentHashMap<>(256, 0.75f, 4);

    private static final int SLOT_INPUT_LEFT = 0;
    private static final int SLOT_INPUT_RIGHT = 1;
    private static final int SLOT_OUTPUT = 2;

    private static final class Pending {
        String title;
        String placeholder;
        BiConsumer<Player, String> onInput;
        Runnable onCancel;
    }

    private static final class Holder implements InventoryHolder {
        private final String id;
        Holder(String id) { this.id = id; }
        String id() { return id; }
        @Override public Inventory getInventory() { return null; }
    }

    private AnvilInput(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static synchronized void init(QuestManagerPlugin plugin) {
        if (instance == null) instance = new AnvilInput(plugin);
    }

    public static AnvilInput get() {
        return instance;
    }

    public boolean isAvailable() {
        return true;
    }

    public void await(Player p, String title, String placeholder, BiConsumer<Player, String> onInput, Runnable onCancel) {
        if (p == null || !p.isOnline() || onInput == null) return;

        Pending pd = new Pending();
        pd.title = title;
        pd.placeholder = placeholder;
        pd.onInput = onInput;
        pd.onCancel = onCancel;
        pendings.put(p.getUniqueId(), pd);

        String invTitle = title == null || title.isBlank() ? "Input" : title;

        Inventory inv = Bukkit.createInventory(new Holder("ANVIL_INPUT"), org.bukkit.event.inventory.InventoryType.ANVIL, invTitle);

        ItemStack paper = new ItemStack(Material.PAPER);
        ItemMeta pim = paper.getItemMeta();
        pim.setDisplayName(placeholder == null || placeholder.isBlank() ? "type here" : placeholder);
        pim.setLore(Collections.singletonList("rename this paper then click result"));
        pim.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        paper.setItemMeta(pim);

        ItemStack cancel = new ItemStack(Material.BARRIER);
        ItemMeta cim = cancel.getItemMeta();
        cim.setDisplayName("cancel");
        cim.setLore(Collections.singletonList("click to cancel"));
        cim.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        cancel.setItemMeta(cim);

        inv.setItem(SLOT_INPUT_LEFT, paper);
        inv.setItem(SLOT_INPUT_RIGHT, cancel);

        p.openInventory(inv);
    }

    public void cancel(Player p) {
        if (p == null) return;
        Pending pd = pendings.remove(p.getUniqueId());
        if (pd != null && pd.onCancel != null) {
            Bukkit.getScheduler().runTask(plugin, pd.onCancel);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPrepare(PrepareAnvilEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        if (!"ANVIL_INPUT".equals(h.id())) return;

        String text = readRenameText(e.getInventory());
        if (text == null || text.isBlank()) {
            e.setResult(null);
            return;
        }

        ItemStack result = new ItemStack(Material.NAME_TAG);
        ItemMeta im = result.getItemMeta();
        im.setDisplayName(text);
        List<String> lore = new ArrayList<>();
        lore.add("click to confirm");
        im.setLore(lore);
        im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        result.setItemMeta(im);
        e.setResult(result);

        try {
            e.getInventory().setRepairCost(0);
        } catch (Throwable ignored) {}
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        if (!"ANVIL_INPUT".equals(h.id())) return;

        if (!(e.getWhoClicked() instanceof Player p)) return;

        e.setCancelled(true);

        int raw = e.getRawSlot();
        if (raw == SLOT_OUTPUT) {
            String text = readRenameText((AnvilInventory) e.getInventory());
            if (text == null) text = readNameFromItem(e.getCurrentItem());
            final String finalText = safe(text);
            pendingsCompute(p.getUniqueId(), pd -> {
                p.closeInventory();
                Bukkit.getScheduler().runTask(plugin, () -> pd.onInput.accept(p, finalText));
            });
            return;
        }

        if (raw == SLOT_INPUT_RIGHT) {
            pendingsCompute(p.getUniqueId(), pd -> {
                p.closeInventory();
                if (pd.onCancel != null) Bukkit.getScheduler().runTask(plugin, pd.onCancel);
            });
            return;
        }

        if (raw == SLOT_INPUT_LEFT && e.getClick() == ClickType.SHIFT_LEFT) {
            // clear quickly
            AnvilInventory ai = (AnvilInventory) e.getInventory();
            ItemStack base = ai.getItem(SLOT_INPUT_LEFT);
            if (base != null && base.hasItemMeta()) {
                ItemMeta im = base.getItemMeta();
                im.setDisplayName("");
                base.setItemMeta(im);
                ai.setItem(SLOT_INPUT_LEFT, base);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        if (!"ANVIL_INPUT".equals(h.id())) return;

        HumanEntity he = e.getPlayer();
        if (!(he instanceof Player p)) return;

        Pending pd = pendings.remove(p.getUniqueId());
        if (pd != null && pd.onCancel != null) {
            Bukkit.getScheduler().runTask(plugin, pd.onCancel);
        }
    }

    private void pendingsCompute(UUID uid, java.util.function.Consumer<Pending> then) {
        Pending pd = pendings.remove(uid);
        if (pd != null && then != null) then.accept(pd);
    }

    private String readRenameText(AnvilInventory inv) {
        try {
            Method m = inv.getClass().getMethod("getRenameText");
            Object s = m.invoke(inv);
            if (s instanceof String) return (String) s;
            if (s != null) return String.valueOf(s);
        } catch (Throwable ignored) {
        }
        try {
            ItemStack res = inv.getItem(SLOT_OUTPUT);
            String fromResult = readNameFromItem(res);
            if (fromResult != null && !fromResult.isBlank()) return fromResult;
        } catch (Throwable ignored) {}
        try {
            ItemStack left = inv.getItem(SLOT_INPUT_LEFT);
            String fromLeft = readNameFromItem(left);
            if (fromLeft != null && !fromLeft.isBlank()) return fromLeft;
        } catch (Throwable ignored) {}
        return null;
    }

    private String readNameFromItem(ItemStack it) {
        if (it == null) return null;
        if (!it.hasItemMeta()) return null;
        ItemMeta im = it.getItemMeta();
        if (im == null) return null;
        if (im.hasDisplayName()) return im.getDisplayName();
        return null;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
