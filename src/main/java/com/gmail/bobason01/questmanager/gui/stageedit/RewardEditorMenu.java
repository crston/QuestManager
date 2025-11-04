package com.gmail.bobason01.questmanager.gui.stageedit;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.reward.RewardEntry;
import com.gmail.bobason01.questmanager.core.reward.RewardSet;
import com.gmail.bobason01.questmanager.core.reward.RewardType;
import com.gmail.bobason01.questmanager.gui.ConfirmMenu;
import com.gmail.bobason01.questmanager.gui.GuiHolder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RewardEditorMenu
 * - RewardSet 편집 GUI
 * - 아이템, 돈, 명령어, 경험치 보상 관리
 */
public final class RewardEditorMenu {

    private final QuestManagerPlugin plugin;
    private final Map<Player, String[]> session = new ConcurrentHashMap<>();

    public RewardEditorMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, String questId, String rewardSetId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        RewardSet set = def.getRewardSet(rewardSetId);
        if (set == null) {
            p.sendMessage("§c보상 세트를 찾을 수 없습니다: " + rewardSetId);
            return;
        }
        session.put(p, new String[]{questId, rewardSetId});

        Inventory inv = Bukkit.createInventory(new GuiHolder("REWARD_EDIT"), 54, "§b보상 편집: " + rewardSetId);
        fill(inv, Material.BLACK_STAINED_GLASS_PANE);

        // 기존 보상 표시
        int i = 0;
        for (RewardEntry entry : set.getEntries()) {
            if (i >= 36) break;
            inv.setItem(i, create(Material.PAPER, "§f" + entry.getType() + ": " + entry.getValue(),
                    List.of("§7수량: " + entry.getAmount(), "§f좌클릭: 수정", "§f우클릭: 삭제")));
            i++;
        }

        inv.setItem(45, create(Material.GOLD_BLOCK, "§a+ 아이템 보상 추가", List.of("§7아이템 이름을 입력")));
        inv.setItem(46, create(Material.EXPERIENCE_BOTTLE, "§a+ 경험치 추가", List.of("§7수량 입력")));
        inv.setItem(47, create(Material.SUNFLOWER, "§a+ 돈 추가", List.of("§7수량 입력")));
        inv.setItem(48, create(Material.COMMAND_BLOCK, "§a+ 명령어 추가", List.of("§7명령어 입력")));
        inv.setItem(53, create(Material.BARRIER, "§c돌아가기", List.of("§7보상 목록으로 돌아갑니다")));

        p.openInventory(inv);
    }

    public void click(Player p, Inventory inv, int slot, ClickType type) {
        String[] data = session.get(p);
        if (data == null) return;
        String questId = data[0];
        String rewardSetId = data[1];

        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        RewardSet set = def.getRewardSet(rewardSetId);
        if (set == null) return;

        // 보상 수정/삭제
        if (slot >= 0 && slot < 36) {
            List<RewardEntry> entries = new ArrayList<>(set.getEntries());
            if (slot >= entries.size()) return;
            RewardEntry e = entries.get(slot);

            if (type == ClickType.RIGHT) {
                ConfirmMenu c = plugin.gui().confirm();
                c.open(p, "§c보상 삭제 확인", new ConfirmMenu.Handler() {
                    @Override
                    public void onYes(Player player) {
                        set.removeEntry(e);
                        plugin.repo().saveAsync(def);
                        Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, rewardSetId));
                    }

                    @Override
                    public void onNo(Player player) {
                        Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, rewardSetId));
                    }
                });
                return;
            }

            p.sendMessage("§e보상 수정은 아직 GUI 편집기로 구현되지 않았습니다. 직접 제거 후 다시 추가하세요.");
            return;
        }

        // 하단 버튼 처리
        switch (slot) {
            case 45 -> { // 아이템 추가
                p.closeInventory();
                p.sendMessage("§e추가할 아이템 이름을 입력하세요 (예: DIAMOND|5)");
                plugin.gui().chat().await(p, "reward_item", (player, input) -> {
                    if (input == null || input.trim().isEmpty()) return;
                    String[] parts = input.split("\\|");
                    String mat = parts[0].trim();
                    int amt = parts.length > 1 ? parseIntSafe(parts[1], 1) : 1;
                    set.addEntry(new RewardEntry(RewardType.ITEM, mat, amt));
                    plugin.repo().saveAsync(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open(player, questId, rewardSetId));
                });
            }
            case 46 -> { // 경험치 추가
                p.closeInventory();
                p.sendMessage("§e추가할 경험치 양을 입력하세요");
                plugin.gui().chat().await(p, "reward_exp", (player, input) -> {
                    int amt = parseIntSafe(input, 0);
                    set.addEntry(new RewardEntry(RewardType.EXP, "exp", amt));
                    plugin.repo().saveAsync(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open(player, questId, rewardSetId));
                });
            }
            case 47 -> { // 돈 추가
                p.closeInventory();
                p.sendMessage("§e추가할 돈의 양을 입력하세요");
                plugin.gui().chat().await(p, "reward_money", (player, input) -> {
                    int amt = parseIntSafe(input, 0);
                    set.addEntry(new RewardEntry(RewardType.MONEY, "money", amt));
                    plugin.repo().saveAsync(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open(player, questId, rewardSetId));
                });
            }
            case 48 -> { // 명령어 추가
                p.closeInventory();
                p.sendMessage("§e추가할 명령어를 입력하세요 (예: broadcast %player% 획득!)");
                plugin.gui().chat().await(p, "reward_cmd", (player, input) -> {
                    if (input == null || input.trim().isEmpty()) return;
                    set.addEntry(new RewardEntry(RewardType.COMMAND, input, 1));
                    plugin.repo().saveAsync(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open(player, questId, rewardSetId));
                });
            }
            case 53 -> plugin.gui().reward().open(p, questId);
        }
    }

    private void fill(Inventory inv, Material glass) {
        ItemStack item = new ItemStack(glass);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, item);
    }

    private ItemStack create(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null) meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }
}
