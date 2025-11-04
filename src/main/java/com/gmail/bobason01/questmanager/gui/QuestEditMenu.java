package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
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

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public final class QuestEditMenu implements Listener {

    private final QuestManagerPlugin plugin;

    public QuestEditMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player p, String questId) {
        QuestDefinition def = plugin.repo().get(questId);
        if (def == null) {
            p.sendMessage("§c존재하지 않는 퀘스트: " + questId);
            return;
        }

        String title = "§d퀘스트 편집 §7| §f" + def.getDisplayName();
        Inventory inv = Bukkit.createInventory(new GuiHolder("Q_EDIT:" + def.getId()), 54, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        fill(inv);

        inv.setItem(10, icon(Material.NAME_TAG, "§f이름", List.of("§7좌클릭: 채팅입력")));
        inv.setItem(11, icon(Material.PAPER, "§f로어", buildLoreLines(def.getLore())));

        inv.setItem(12, icon(def.getIcon(), "§f아이콘 설정",
                List.of("§7좌클릭: 채팅으로 MATERIAL 입력",
                        "§7인벤토리 아이템 클릭: 아이콘으로 적용",
                        "§7현재: §f" + def.getIcon().name(),
                        "§7모델데이터: §e" + def.getModelData())));

        inv.setItem(13, icon(Material.ITEM_FRAME, "§f모델 데이터: §e" + def.getModelData(),
                List.of("§7좌클릭: 숫자 입력")));

        inv.setItem(14, icon(Material.BOOK, "§f스테이지 편집", List.of("§7좌클릭: 열기")));

        inv.setItem(20, icon(Material.REPEATER, "§f완료 가능 횟수: §e" + def.getMaxCompletions(),
                List.of("§7좌클릭: 숫자 입력", "§7-1 = 무제한", "§70 = 1회 수행")));

        inv.setItem(21, icon(Material.LEVER, "§f시작 설정", buildStartModeLore(def)));

        inv.setItem(22, icon(Material.CLOCK, "§f쿨타임: §e" + def.getCooldown() + "s",
                List.of("§7좌클릭: 초 단위 숫자 입력")));

        inv.setItem(23, icon(Material.LAVA_BUCKET, "§c퀘스트 삭제", List.of("§7좌클릭: 삭제 확인")));

        inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
        inv.setItem(49, icon(Material.BARRIER, "§f닫기", null));
        inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));

        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    private List<String> buildLoreLines(List<String> lore) {
        List<String> lines = new ArrayList<>();
        lines.add("§7좌클릭: 한 줄 추가");
        lines.add("§7우클릭: 마지막 줄 삭제");
        lines.add("§7현재 로어:");
        if (lore == null || lore.isEmpty()) {
            lines.add("§8(없음)");
        } else {
            for (int i = 0; i < lore.size(); i++) {
                lines.add("§8" + (i + 1) + ". §f" + lore.get(i));
            }
        }
        return lines;
    }

    private List<String> buildStartModeLore(QuestDefinition def) {
        String mode = def.getStartModeType();
        String noCancel = def.isNoCancel() ? "§c취소 불가 " : "";
        String noRe = def.isNoReaccept() ? "§c재수령 불가" : "";
        String flags = (noCancel + noRe).trim();
        if (flags.isEmpty()) flags = "§7없음";

        return List.of(
                "§7현재 모드: §e" + mode,
                "§7플래그: " + flags,
                "§8좌 클릭: 자동 / 수동 / NPC 우클릭",
                "§8우 클릭: 취소 불가 / 재수령 불가"
        );
    }

    private void fill(Inventory inv) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();
        fm.setDisplayName(" ");
        filler.setItemMeta(fm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m == null ? Material.BOOK : m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    private String extractId(Inventory inv) {
        if (!(inv.getHolder() instanceof GuiHolder gh)) return null;
        String id = gh.id();
        if (id == null || !id.startsWith("Q_EDIT:")) return null;
        return id.substring("Q_EDIT:".length());
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!gh.id().startsWith("Q_EDIT:")) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        String qid = extractId(e.getInventory());
        if (qid == null) return;

        QuestDefinition def = plugin.repo().get(qid);
        if (def == null) return;

        // ✅ 플레이어 인벤토리 클릭 시 아이콘 자동 설정
        if (e.getClickedInventory() != null && e.getClickedInventory().equals(e.getView().getBottomInventory())) {
            ItemStack clicked = e.getCurrentItem();
            if (clicked != null && clicked.getType() != Material.AIR) {
                def.setIcon(clicked.getType());
                if (clicked.hasItemMeta() && clicked.getItemMeta().hasCustomModelData()) {
                    def.setModelData(clicked.getItemMeta().getCustomModelData());
                } else {
                    def.setModelData(0);
                }
                plugin.repo().save(def);
                plugin.gui().sound(p, "edit");
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
                e.setCancelled(true);
                return;
            }
        }

        int slot = e.getRawSlot();

        // ✅ GUI 내부 클릭 시만 제어
        if (e.getClickedInventory() != null && e.getClickedInventory().equals(e.getView().getTopInventory())) {
            if (slot != 12) e.setCancelled(true);
        }

        // 이름 변경
        if (slot == 10 && e.isLeftClick()) {
            p.closeInventory();
            ChatInput.get().request(p, "§e퀘스트 이름 입력", msg -> {
                if (msg != null && !msg.isBlank()) def.setName(msg);
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
            return;
        }

        // 로어 수정
        if (slot == 11) {
            if (e.isLeftClick()) {
                p.closeInventory();
                ChatInput.get().request(p, "§e로어 한 줄 입력", msg -> {
                    if (msg != null && !msg.isBlank()) {
                        List<String> lore = new ArrayList<>(def.getLore());
                        lore.add(msg);
                        def.setLore(lore);
                        plugin.repo().save(def);
                    }
                    Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
                }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
                return;
            }
            if (e.isRightClick()) {
                List<String> lore = new ArrayList<>(def.getLore());
                if (!lore.isEmpty()) lore.remove(lore.size() - 1);
                def.setLore(lore);
                plugin.repo().save(def);
                open(p, def.getId());
                return;
            }
        }

        // 아이콘 설정 (GUI 버튼)
        if (slot == 12 && e.isLeftClick()) {
            p.closeInventory();
            ChatInput.get().request(p, "§eMATERIAL 이름 입력 (예: DIAMOND_SWORD)", msg -> {
                try {
                    def.setIcon(Material.valueOf(msg.toUpperCase(Locale.ROOT)));
                } catch (Exception ex) {
                    p.sendMessage("§c잘못된 Material입니다.");
                }
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
            return;
        }

        // 모델 데이터
        if (slot == 13 && e.isLeftClick()) {
            p.closeInventory();
            ChatInput.get().request(p, "§e모델데이터 숫자 입력", msg -> {
                try { def.setModelData(Integer.parseInt(msg)); } catch (Exception ignored) {}
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
            return;
        }

        // 스테이지 편집
        if (slot == 14 && e.isLeftClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, def.getId()));
            return;
        }

        // 완료 가능 횟수
        if (slot == 20 && e.isLeftClick()) {
            p.closeInventory();
            ChatInput.get().request(p, "§e완료 가능 횟수 (-1=무제한, 0=1회)", msg -> {
                try { def.setMaxCompletions(Integer.parseInt(msg)); } catch (Exception ignored) {}
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
            return;
        }

        // 시작 설정
        if (slot == 21) {
            if (e.isLeftClick()) {
                def.nextStartModeType();
            } else if (e.isRightClick() && !e.isShiftClick()) {
                def.setNoCancel(!def.isNoCancel());
            } else if (e.isShiftClick() && e.isRightClick()) {
                def.setNoReaccept(!def.isNoReaccept());
            }
            plugin.repo().save(def);
            open(p, def.getId());
            plugin.gui().sound(p, "edit");
            return;
        }

        // 쿨타임
        if (slot == 22 && e.isLeftClick()) {
            p.closeInventory();
            ChatInput.get().request(p, "§e쿨타임 (초)", msg -> {
                try { def.setCooldown(Integer.parseInt(msg)); } catch (Exception ignored) {}
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId()));
            }, () -> Bukkit.getScheduler().runTask(plugin, () -> open(p, def.getId())));
            return;
        }

        // 삭제
        if (slot == 23 && e.isLeftClick()) {
            plugin.gui().confirm().open(p, "§c퀘스트 삭제: " + def.getId() + " ?", new ConfirmMenu.Handler() {
                @Override
                public void onYes(Player pp) {
                    try {
                        File dataDir = plugin.getDataFolder();
                        File src = new File(new File(dataDir, "quests"), def.getId() + ".yml");
                        File trDir = new File(new File(dataDir, "trash/quests/" + def.getId()), "");
                        if (!trDir.exists()) trDir.mkdirs();
                        File dst = unique(trDir, "quest", "yml");
                        if (src.exists()) Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } catch (Exception ignored) {}
                    plugin.repo().delete(def.getId());
                    Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().list().open(pp, 0));
                }
                @Override public void onNo(Player pp) { }
            });
        }
    }

    private File unique(File dir, String base, String ext) {
        int i = 0;
        while (true) {
            File f = new File(dir, base + (i == 0 ? "" : "(" + i + ")") + "." + ext);
            if (!f.exists()) return f;
            i++;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!gh.id().startsWith("Q_EDIT:")) return;
        Set<Integer> slots = e.getRawSlots();
        boolean allInsideGui = slots.stream().allMatch(s -> s < e.getInventory().getSize());
        if (allInsideGui) e.setCancelled(true);
    }

    public void click(Player p, Inventory inv, int slot, ClickType type) { }
}
