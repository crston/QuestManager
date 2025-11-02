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
 * - 모든 GUI 클릭 및 닫기 이벤트 중앙 처리기
 * - 각 메뉴별 click() 메서드로 분기
 * - 안전한 비동기/동기 연동 및 세션 자동 관리
 */
public final class GuiClickListener implements Listener {

    private final QuestManagerPlugin plugin;

    public GuiClickListener(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder holder)) return;

        String menu = holder.id();
        int slot = e.getSlot();
        ClickType type = e.getClick();
        e.setCancelled(true); // GUI 내 아이템 이동 방지

        Inventory inv = e.getInventory();
        if (menu == null) return;

        try {
            switch (menu.toUpperCase()) {
                // ===========================
                // 퀘스트 목록 (메인 메뉴)
                // ===========================
                case "QUEST_LIST" -> {
                    plugin.gui().list().click(p, inv, slot, type);
                    return;
                }

                // ===========================
                // 퀘스트 편집 GUI
                // ===========================
                case "QUEST_EDIT" -> {
                    QuestDefinition def = resolveQuest(inv);
                    if (def == null) return;

                    // 아이콘 설정 슬롯(10번)에 커서 아이템 드래그 시
                    if (slot == 10) {
                        ItemStack cursor = e.getCursor();
                        if (cursor != null && !cursor.getType().isAir()) {
                            def.setIcon(cursor.getType());
                            def.setModelData(cursor.hasItemMeta() && cursor.getItemMeta().hasCustomModelData()
                                    ? cursor.getItemMeta().getCustomModelData() : 0);
                            plugin.repo().save(def);
                            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().edit().open(p, def.getId()));
                            return;
                        }
                    }
                    plugin.gui().edit().click(p, def, slot, type);
                    return;
                }

                // ===========================
                // 스테이지 편집 GUI
                // ===========================
                case "STAGE_EDIT" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    plugin.gui().stage().click(p, questId, slot, type);
                    return;
                }

                // ===========================
                // 스테이지 이벤트 GUI
                // ===========================
                case "STAGE_EVENT" -> {
                    String questId = extractQuestId(e.getView().getTitle());
                    String stageId = extractStageId(e.getView().getTitle());
                    plugin.gui().event().click(p, questId, stageId, slot, type);
                    return;
                }

                // ===========================
                // 리더보드 GUI
                // ===========================
                case "LEADER", "QM_LEADERBOARD" -> {
                    plugin.gui().leaders().click(p, inv, slot);
                    return;
                }

                // ===========================
                // 확인/취소 메뉴 (예: 퀘스트 취소 확인 등)
                // ===========================
                case "CONFIRM_CANCEL", "CONFIRM_GENERIC" -> {
                    plugin.gui().confirm().click(p, inv, slot);
                    return;
                }

                default -> {
                    // 인식되지 않은 GUI — 무시
                }
            }
        } catch (Exception ex) {
            p.sendMessage("§cGUI 처리 중 오류가 발생했습니다: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof GuiHolder)) return;

        // GUI 닫힐 때 세션 캐시 정리
        plugin.gui().removeSession(p);
    }

    // ==============================
    // 내부 헬퍼 메서드
    // ==============================

    private QuestDefinition resolveQuest(Inventory inv) {
        if (!(inv.getHolder() instanceof GuiHolder holder)) return null;
        String id = holder.id();
        if (id == null || id.isEmpty()) return null;
        if (id.equalsIgnoreCase("QUEST_EDIT")) {
            String questId = extractQuestId(inv.getViewers().isEmpty()
                    ? "" : inv.getViewers().get(0).getOpenInventory().getTitle());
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
