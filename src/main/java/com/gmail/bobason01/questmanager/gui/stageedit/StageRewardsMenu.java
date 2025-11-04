package com.gmail.bobason01.questmanager.gui.stageedit;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import com.gmail.bobason01.questmanager.gui.ChatInput;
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
 * - 아이템 보상: 0~26칸 자유 편집
 * - 명령어 보상: GUI 목록 (좌클릭 수정, 우클릭 삭제, 버튼으로 추가)
 * - 돈, 경험치, 레벨 설정 지원
 */
public final class StageRewardsMenu implements Listener {

    public static final class RewardData {
        public double money = 0;
        public int xp = 0;
        public int level = 0;
        public final List<ItemStack> items = new ArrayList<>();
        public final List<String> commands = new ArrayList<>();
    }

    public static final class Holder extends GuiHolder {
        private final String questId, stageId;
        public Holder(String questId, String stageId) {
            super("STAGE_REWARD:" + questId + ":" + stageId);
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

    public void open(Player p, String questId, String stageId) {
        RewardData init = new RewardData();
        open(p, questId, stageId, init);
    }

    public void open(Player p, String questId, String stageId, RewardData init) {
        String title = "§a보상 편집 §7(" + stageId + ")";
        Inventory inv = Bukkit.createInventory(new Holder(questId, stageId), 54, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        fill(inv);

        // 아이템 보상 구역 (0~26)
        for (int i = 0; i < 27 && i < init.items.size(); i++) {
            inv.setItem(i, init.items.get(i));
        }

        // 돈 / 경험치 / 레벨 설정
        inv.setItem(36, icon(Material.GOLD_INGOT, "§f돈: §e" + init.money, List.of("§7좌클릭: 금액 입력")));
        inv.setItem(37, icon(Material.EXPERIENCE_BOTTLE, "§f경험치: §e" + init.xp, List.of("§7좌클릭: 수치 입력")));
        inv.setItem(38, icon(Material.ENCHANTED_BOOK, "§f레벨: §e" + init.level, List.of("§7좌클릭: 수치 입력")));

        // 명령어 추가 버튼
        inv.setItem(40, icon(Material.COMMAND_BLOCK, "§a명령어 추가", List.of("§7좌클릭: 새 명령어 입력", "§7우클릭: 아무 동작 없음")));

        // 명령어 목록 표시 (41~46)
        int cmdSlot = 41;
        for (String cmd : init.commands) {
            if (cmdSlot > 46) break;
            inv.setItem(cmdSlot++, icon(Material.PAPER, "§f/" + cmd, List.of("§e좌클릭: 수정", "§c우클릭: 삭제")));
        }

        // 돌아가기 / 저장
        inv.setItem(48, icon(Material.BARRIER, "§f돌아가기", null));
        inv.setItem(50, icon(Material.EMERALD_BLOCK, "§a저장", List.of("§7클릭: 저장 후 돌아가기")));

        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta();
        im.setDisplayName(" ");
        f.setItemMeta(im);
        for (int i = 27; i < inv.getSize(); i++) inv.setItem(i, f);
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
        if (slot < 27) return; // 아이템 보상 영역은 자유롭게 조작 가능
        e.setCancelled(true);

        RewardData data = snapshot(e.getInventory());

        // 돈 입력
        if (slot == 36) {
            ChatInput.get().request(p, "§e지급할 금액을 입력하세요.", msg -> {
                try { data.money = Double.parseDouble(msg); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data)));
            return;
        }

        // 경험치 입력
        if (slot == 37) {
            ChatInput.get().request(p, "§e지급할 경험치를 입력하세요.", msg -> {
                try { data.xp = Integer.parseInt(msg); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data)));
            return;
        }

        // 레벨 입력
        if (slot == 38) {
            ChatInput.get().request(p, "§e지급할 레벨을 입력하세요.", msg -> {
                try { data.level = Integer.parseInt(msg); } catch (Exception ignored) {}
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data)));
            return;
        }

        // 명령어 추가
        if (slot == 40) {
            ChatInput.get().request(p, "§e추가할 명령어를 입력하세요. ('/' 없이)", msg -> {
                if (msg != null && !msg.trim().isEmpty()) data.commands.add(msg.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data)));
            return;
        }

        // 명령어 수정/삭제
        if (slot >= 41 && slot <= 46) {
            int idx = slot - 41;
            if (idx < 0 || idx >= data.commands.size()) return;
            if (e.isRightClick()) {
                data.commands.remove(idx);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
            } else if (e.isLeftClick()) {
                String old = data.commands.get(idx);
                ChatInput.get().request(p, "§e명령어 수정 ('/' 없이)", msg -> {
                    if (msg != null && !msg.trim().isEmpty()) data.commands.set(idx, msg.trim());
                    Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data));
                }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId(), data)));
            }
            return;
        }

        // 돌아가기
        if (slot == 48) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, h.questId()));
            return;
        }

        // 저장
        if (slot == 50) {
            QuestDefinition def = plugin.repo().get(h.questId());
            if (def != null) {
                QuestStage st = def.getStage(h.stageId());
                if (st != null) {
                    st.getRewardSet("default").getEntries().clear();
                    if (data.money > 0) st.getRewardSet("default").addMoney((int) data.money);
                    if (data.xp > 0) st.getRewardSet("default").addExp(data.xp);
                    if (data.level > 0) st.getRewardSet("default").addCommand("levelup " + data.level);
                    for (String cmd : data.commands)
                        st.getRewardSet("default").addCommand(cmd);
                }
                plugin.repo().save(def);
            }
            p.sendMessage("§a보상이 저장되었습니다!");
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, h.questId()));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder)) return;
        // 0~26 아이템 영역만 허용
        boolean outside = e.getRawSlots().stream().anyMatch(s -> s < 0 || s > 26);
        if (outside) e.setCancelled(true);
    }

    private RewardData snapshot(Inventory inv) {
        RewardData d = new RewardData();
        d.money = extractDouble(inv.getItem(36));
        d.xp = extractInt(inv.getItem(37));
        d.level = extractInt(inv.getItem(38));
        for (int i = 0; i < 27; i++) {
            ItemStack it = inv.getItem(i);
            if (it != null && it.getType() != Material.AIR) d.items.add(it.clone());
        }
        for (int i = 41; i <= 46; i++) {
            ItemStack it = inv.getItem(i);
            if (it != null && it.hasItemMeta()) {
                String n = it.getItemMeta().getDisplayName();
                if (n != null && n.startsWith("§f/")) d.commands.add(n.replace("§f/", "").trim());
            }
        }
        return d;
    }

    private double extractDouble(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        String name = it.getItemMeta().getDisplayName().replaceAll("[^0-9.]", "");
        try { return Double.parseDouble(name); } catch (Exception e) { return 0; }
    }

    private int extractInt(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        String name = it.getItemMeta().getDisplayName().replaceAll("[^0-9]", "");
        try { return Integer.parseInt(name); } catch (Exception e) { return 0; }
    }
}
