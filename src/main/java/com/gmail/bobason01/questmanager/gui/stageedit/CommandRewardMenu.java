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
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * CommandRewardMenu
 * - 스테이지 명령어 보상 관리 GUI
 * - 명령어 목록 확인 / 수정 / 삭제 / 추가
 */
public final class CommandRewardMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public CommandRewardMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static final class Holder extends GuiHolder {
        private final String questId, stageId;
        public Holder(String questId, String stageId) {
            super("CMD_REWARD:" + questId + ":" + stageId);
            this.questId = questId;
            this.stageId = stageId;
        }
        public String questId() { return questId; }
        public String stageId() { return stageId; }
    }

    public void open(Player p, String questId, String stageId) {
        String title = "§b명령어 보상 §7(" + stageId + ")";
        Inventory inv = Bukkit.createInventory(new Holder(questId, stageId), 54, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) return;
        QuestStage st = def.getStage(stageId);
        if (st == null) return;

        var cmds = st.getRewardSet("default").getEntries().stream()
                .filter(e -> e.getType().name().equalsIgnoreCase("COMMAND"))
                .map(e -> e.getValue())
                .toList();

        fill(inv);

        int idx = 10;
        for (String cmd : cmds) {
            inv.setItem(idx++, icon(Material.PAPER, "§f/" + cmd,
                    List.of("§7좌클릭: 수정", "§7우클릭: 삭제")));
        }

        inv.setItem(45, icon(Material.BARRIER, "§f돌아가기", null));
        inv.setItem(49, icon(Material.EMERALD_BLOCK, "§a새 명령어 추가", List.of("§7쉬프트+좌클릭: 입력창 열기")));

        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta();
        im.setDisplayName(" ");
        f.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, f);
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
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

        e.setCancelled(true);

        int slot = e.getRawSlot();
        QuestDefinition def = plugin.repo().get(h.questId());
        if (def == null) return;
        QuestStage st = def.getStage(h.stageId());
        if (st == null) return;

        var entries = st.getRewardSet("default").getEntries();

        // 돌아가기
        if (slot == 45) {
            Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.gui().stageRewards().open(p, h.questId(), h.stageId()));
            return;
        }

        // 새 명령어 추가
        if (slot == 49 && e.isShiftClick()) {
            ChatInput.get().request(p, "§e추가할 명령어를 입력하세요. ('/' 없이)",
                    msg -> {
                        if (msg != null && !msg.trim().isEmpty())
                            st.getRewardSet("default").addCommand(msg.trim());
                        plugin.repo().save(def);
                        Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId()));
                    },
                    () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId())));
            return;
        }

        // 명령어 수정 / 삭제
        if (slot >= 10 && slot <= 43) {
            int idx = slot - 10;
            var cmds = entries.stream()
                    .filter(en -> en.getType().name().equalsIgnoreCase("COMMAND"))
                    .toList();
            if (idx >= cmds.size()) return;

            var target = cmds.get(idx);
            if (e.isLeftClick()) {
                ChatInput.get().request(p, "§e명령어 수정 ('/' 없이)",
                        msg -> {
                            if (msg != null && !msg.trim().isEmpty()) target.setValue(msg.trim());
                            plugin.repo().save(def);
                            Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId()));
                        },
                        () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId())));
            } else if (e.isRightClick()) {
                entries.remove(target);
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, h.questId(), h.stageId()));
            }
        }
    }
}
