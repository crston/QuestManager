package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * GuiClickListener
 * - 모든 GUI 클릭/닫기 이벤트 중앙 라우팅
 * - GUI 식별자(id)에 따라 GuiManager 서브 시스템에 위임
 */
public final class GuiClickListener implements Listener {

    private final QuestManagerPlugin plugin;

    public GuiClickListener(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        if (!(e.getInventory().getHolder() instanceof GuiHolder holder)) return;

        String menu = holder.id();
        int slot = e.getSlot();
        ClickType type = e.getClick();
        Inventory inv = e.getInventory();
        if (menu == null) return;
        boolean cancel = true;

        try {
            switch (menu.toUpperCase()) {
                case "QUEST_LIST" -> plugin.gui().list().click(p, inv, slot, type);
                case "QUEST_EDIT" -> {
                    QuestDefinition def = resolveQuest(inv);
                    if (def == null) break;
                    if (slot == 10) {
                        ItemStack cursor = e.getCursor();
                        if (cursor != null && !cursor.getType().isAir()) {
                            def.setIcon(cursor.getType());
                            def.setModelData(cursor.hasItemMeta() && cursor.getItemMeta().hasCustomModelData()
                                    ? cursor.getItemMeta().getCustomModelData() : 0);
                            plugin.repo().save(def);
                            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, def.getId()));
                            break;
                        }
                    }
                    plugin.gui().edit().click(p, p.getOpenInventory().getTopInventory(), slot, type);
                }
                case "STAGE_EDIT" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    plugin.gui().stage().click(p, questId, slot, type);
                }
                case "STAGE_EVENT" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().customEvent().click(p, questId, stageId, slot, type);
                }
                case "STAGE_EVENT_SELECT" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().eventSelector().click(p, questId, stageId, slot, type, inv);
                }
                case "STAGE_COND_START" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().condStart().click(p, questId, stageId, slot, type);
                }
                case "STAGE_COND_SUCCESS" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().condSuccess().click(p, questId, stageId, slot, type);
                }
                case "STAGE_COND_FAIL" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().condFail().click(p, questId, stageId, slot, type);
                }
                case "STAGE_REWARD" -> {
                    // StageRewardsMenu 내부에서 리스너 처리됨 → 별도 처리 불필요
                    cancel = true;
                }
                case "LEADER", "QM_LEADERBOARD" -> plugin.gui().leaderboard().click(p, inv, slot);
                default -> {
                    if (menu.startsWith("CONFIRM_")) plugin.gui().confirm().click(p, inv, slot);
                }
            }
        } catch (Exception ex) {
            p.sendMessage("§cGUI 오류: " + ex.getMessage());
            ex.printStackTrace();
        }
        if (cancel) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;
        plugin.gui().removeSession(p);
    }

    private QuestDefinition resolveQuest(Inventory inv) {
        if (!(inv.getHolder() instanceof GuiHolder)) return null;
        GuiHolder holder = (GuiHolder) inv.getHolder();
        String id = holder.id();
        if (id == null || id.isEmpty()) return null;
        if (id.equalsIgnoreCase("QUEST_EDIT")) {
            String questId = extractQuestId(inv.getViewers().isEmpty() ? "" :
                    inv.getViewers().get(0).getOpenInventory().getTitle());
            return plugin.repo().get(questId);
        }
        return null;
    }

    private String extractQuestId(String title) {
        if (title == null) return "";
        int s = title.indexOf('(');
        int e = title.indexOf(')');
        if (s == -1 || e == -1 || e <= s) return "";
        String inner = title.substring(s + 1, e).trim();
        int c = inner.indexOf(':');
        if (c >= 0) inner = inner.substring(0, c).trim();
        return inner.toLowerCase();
    }

    private String extractStageId(String title) {
        if (title == null) return "0";
        int s = title.indexOf('(');
        int e = title.indexOf(')');
        if (s == -1 || e == -1 || e <= s) return "0";
        String inner = title.substring(s + 1, e).trim();
        int c = inner.indexOf(':');
        if (c < 0) return "0";
        return inner.substring(c + 1).trim();
    }
}
