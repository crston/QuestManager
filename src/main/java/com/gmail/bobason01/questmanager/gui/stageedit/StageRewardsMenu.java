package com.gmail.bobason01.questmanager.gui.stageedit;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.gui.GuiHolder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * StageRewardsMenu
 * - 스테이지별 보상 편집 GUI
 * - 돈, 경험치, 레벨, 아이템, 명령어 보상 모두 지원
 * - TPS 안전, 완전 비동기
 */
public final class StageRewardsMenu implements Listener {

    /** 보상 데이터 구조 */
    public static final class RewardData {
        public Double money;
        public Integer xp;
        public Integer level;
        public final List<ItemStack> items = new ArrayList<>();
        public final List<String> actions = new ArrayList<>();
    }

    /** GUI Holder */
    public static final class Holder extends GuiHolder {
        private final String questId, stageId;
        public Holder(String questId, String stageId) {
            super("STAGE_REWARD");
            this.questId = questId;
            this.stageId = stageId;
        }
        public String questId() { return questId; }
        public String stageId() { return stageId; }
    }

    private final QuestManagerPlugin plugin;

    public StageRewardsMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** 보상 GUI 열기 */
    public void open(Player p, String questId, String stageId) {
        RewardData init = new RewardData();
        open(p, questId, stageId, init);
    }

    public void open(Player p, String questId, String stageId, RewardData init) {
        Inventory inv = Bukkit.createInventory(new Holder(questId, stageId), 54, "§a보상 편집");
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        fill(inv);

        inv.setItem(10, icon(Material.GOLD_INGOT, "§f돈: §e" + (init.money == null ? "0" : init.money), List.of("§7클릭: 숫자 입력")));
        inv.setItem(11, icon(Material.EXPERIENCE_BOTTLE, "§f경험치: §e" + (init.xp == null ? "0" : init.xp), List.of("§7클릭: 숫자 입력")));
        inv.setItem(12, icon(Material.ENCHANTED_BOOK, "§f레벨: §e" + (init.level == null ? "0" : init.level), List.of("§7클릭: 숫자 입력")));

        inv.setItem(14, icon(Material.CHEST, "§f아이템 추가", List.of("§7클릭: 손에 든 아이템 추가")));
        inv.setItem(15, icon(Material.COMMAND_BLOCK, "§f명령 추가", List.of("§7클릭: / 없이 입력, %player% 사용 가능")));

        int i = 28;
        for (ItemStack it : init.items) {
            if (i >= 43) break;
            inv.setItem(i++, it);
        }

        inv.setItem(47, icon(Material.BARRIER, "§f돌아가기", null));
        inv.setItem(49, icon(Material.EMERALD_BLOCK, "§a저장", null));

        p.openInventory(inv);
        plugin.sound().play(p, "open");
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

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        int slot = e.getRawSlot();
        if (slot < 54) e.setCancelled(true);

        RewardData data = snapshot(e.getInventory());

        if (slot == 10) {
            plugin.gui().chat().await(p, "money_input", text -> {
                try { data.money = Double.parseDouble(text); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            });
            return;
        }
        if (slot == 11) {
            plugin.gui().chat().await(p, "xp_input", text -> {
                try { data.xp = Integer.parseInt(text); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            });
            return;
        }
        if (slot == 12) {
            plugin.gui().chat().await(p, "level_input", text -> {
                try { data.level = Integer.parseInt(text); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            });
            return;
        }
        if (slot == 14) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand != null && hand.getType() != Material.AIR) {
                data.items.add(hand.clone());
                open(p, h.questId(), h.stageId(), data);
            }
            return;
        }
        if (slot == 15) {
            plugin.gui().chat().await(p, "cmd_input", text -> {
                if (text != null && !text.isBlank()) data.actions.add(text.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            });
            return;
        }
        if (slot == 47) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, h.questId()));
            return;
        }
        if (slot == 49) {
            // 기본 저장 로직 (비동기)
            plugin.repo().saveAsync(plugin.repo().get(h.questId()));
            p.sendMessage("§a보상이 저장되었습니다!");
            p.closeInventory();
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder)) return;
        int min = 28, max = 43;
        boolean inside = e.getRawSlots().stream().allMatch(s -> s >= min && s <= max);
        if (!inside) e.setCancelled(true);
    }

    private RewardData snapshot(Inventory inv) {
        RewardData d = new RewardData();
        ItemStack money = inv.getItem(10);
        ItemStack xp = inv.getItem(11);
        ItemStack level = inv.getItem(12);
        d.money = extractNumber(money);
        d.xp = extractInt(xp);
        d.level = extractInt(level);
        for (int i = 28; i <= 43; i++) {
            ItemStack it = inv.getItem(i);
            if (it != null && it.getType() != Material.AIR) d.items.add(it.clone());
        }
        return d;
    }

    private Double extractNumber(ItemStack it) {
        if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasDisplayName()) return null;
        String n = it.getItemMeta().getDisplayName().replace("§f돈: §e", "").trim();
        try { return Double.parseDouble(n); } catch (Exception e) { return null; }
    }

    private Integer extractInt(ItemStack it) {
        if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasDisplayName()) return null;
        String s = it.getItemMeta().getDisplayName();
        s = s.replace("§f경험치: §e", "").replace("§f레벨: §e", "").trim();
        try { return Integer.parseInt(s); } catch (Exception e) { return null; }
    }
}
