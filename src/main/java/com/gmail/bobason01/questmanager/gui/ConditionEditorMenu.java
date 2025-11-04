package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * ConditionEditorMenu
 * - 퀘스트 스테이지 조건 편집 GUI
 * - START / SUCCESS / FAIL 조건 추가 및 삭제 가능
 * - TPS 친화적이며 비동기-동기 안전 설계
 */
public final class ConditionEditorMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public ConditionEditorMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId, String stageId) {
        Inventory inv = Bukkit.createInventory(new GuiHolder("COND:" + questId + ":" + stageId), 54, "§a조건 편집");
        ((GuiHolder) inv.getHolder()).setInventory(inv);
        fill(inv);

        inv.setItem(10, plugin.gui().icon(Material.EMERALD, "§fSTART 조건", List.of("§7클릭: 한 줄 추가")));
        inv.setItem(19, plugin.gui().icon(Material.BARRIER, "§fSTART 전체 삭제", null));
        inv.setItem(28, plugin.gui().icon(Material.ARROW, "§f돌아가기", null));

        inv.setItem(12, plugin.gui().icon(Material.DIAMOND, "§fSUCCESS 조건", List.of("§7클릭: 한 줄 추가")));
        inv.setItem(21, plugin.gui().icon(Material.BARRIER, "§fSUCCESS 전체 삭제", null));

        inv.setItem(14, plugin.gui().icon(Material.REDSTONE, "§fFAIL 조건", List.of("§7클릭: 한 줄 추가")));
        inv.setItem(23, plugin.gui().icon(Material.BARRIER, "§fFAIL 전체 삭제", null));

        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    private void fill(Inventory inv) {
        ItemStack f = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = f.getItemMeta();
        if (im != null) im.setDisplayName(" ");
        f.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, f);
    }

    private String[] parse(Inventory inv) {
        InventoryHolder holder = inv.getHolder();
        if (!(holder instanceof GuiHolder gh)) return null;
        if (gh.id() == null || !gh.id().startsWith("COND:")) return null;
        String[] sp = gh.id().split(":");
        if (sp.length < 3) return null;
        return new String[]{sp[1], sp[2]};
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory inv = e.getInventory();
        if (!(inv.getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("COND:")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        String[] id = parse(inv);
        if (id == null) return;
        String qid = id[0], sid = id[1];

        var def = plugin.repo().get(qid);
        if (def == null) return;

        int idx = safeIndex(sid);
        QuestStage st = def.getStageByIndex(idx);
        if (st == null) {
            String newId = "stage" + idx;
            st = new QuestStage(newId);
            def.getStages().put(newId, st);
        }

        QuestStage stageRef = st;
        int slot = e.getRawSlot();

        if (slot == 28) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, qid));
            return;
        }

        // START 조건 추가
        if (slot == 10) {
            plugin.gui().chat().await(p, "cond_start_add", (player, text) -> {
                if (text != null && !text.trim().isEmpty()) {
                    List<String> list = new ArrayList<>(stageRef.getStartConditions());
                    list.add(text.trim());
                    stageRef.setStartConditions(list);
                    plugin.repo().save(def);
                }
                Bukkit.getScheduler().runTask(plugin, () -> open(player, qid, sid));
            });
            return;
        }

        // SUCCESS 조건 추가
        if (slot == 12) {
            plugin.gui().chat().await(p, "cond_success_add", (player, text) -> {
                if (text != null && !text.trim().isEmpty()) {
                    List<String> list = new ArrayList<>(stageRef.getSuccessConditions());
                    list.add(text.trim());
                    stageRef.setSuccessConditions(list);
                    plugin.repo().save(def);
                }
                Bukkit.getScheduler().runTask(plugin, () -> open(player, qid, sid));
            });
            return;
        }

        // FAIL 조건 추가
        if (slot == 14) {
            plugin.gui().chat().await(p, "cond_fail_add", (player, text) -> {
                if (text != null && !text.trim().isEmpty()) {
                    List<String> list = new ArrayList<>(stageRef.getFailConditions());
                    list.add(text.trim());
                    stageRef.setFailConditions(list);
                    plugin.repo().save(def);
                }
                Bukkit.getScheduler().runTask(plugin, () -> open(player, qid, sid));
            });
            return;
        }

        // START 전체 삭제
        if (slot == 19) {
            stageRef.setStartConditions(new ArrayList<>());
            plugin.repo().save(def);
            Bukkit.getScheduler().runTask(plugin, () -> open(p, qid, sid));
            return;
        }

        // SUCCESS 전체 삭제
        if (slot == 21) {
            stageRef.setSuccessConditions(new ArrayList<>());
            plugin.repo().save(def);
            Bukkit.getScheduler().runTask(plugin, () -> open(p, qid, sid));
            return;
        }

        // FAIL 전체 삭제
        if (slot == 23) {
            stageRef.setFailConditions(new ArrayList<>());
            plugin.repo().save(def);
            Bukkit.getScheduler().runTask(plugin, () -> open(p, qid, sid));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("COND:")) return;
        e.setCancelled(true);
    }

    private int safeIndex(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
