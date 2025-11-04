package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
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
        if (def == null) { p.sendMessage("§c존재하지 않는 퀘스트: " + questId); return; }

        String title = "§d퀘스트 편집 §7| §f" + def.getDisplayName();
        Inventory inv = Bukkit.createInventory(new GuiHolder("Q_EDIT:" + def.getId()), 54, title);
        ((GuiHolder)inv.getHolder()).setInventory(inv);

        fill(inv);

        // 1 이름
        inv.setItem(10, icon(Material.NAME_TAG, "§f이름", List.of("§7좌클릭: 채팅입력")));
        // 2 로어
        inv.setItem(11, icon(Material.PAPER, "§f로어", List.of("§7좌클릭: 채팅입력 (| 로 줄바꿈)")));
        // 3 아이콘(드래그 투드롭)
        ItemStack iconIt = new ItemStack(def.getIcon());
        ItemMeta im = iconIt.getItemMeta();
        im.setDisplayName("§f아이콘");
        iconIt.setItemMeta(im);
        inv.setItem(12, iconIt);
        // 4 커스텀 모델 데이터
        inv.setItem(13, icon(Material.ITEM_FRAME, "§f모델 데이터: §e" + def.getModelData(), List.of("§7좌클릭: 숫자 입력")));
        // ㅅ 스테이지 목록 열기
        inv.setItem(14, icon(Material.BOOK, "§f스테이지 편집", List.of("§7좌클릭: 열기", "§7쉬프트+우클릭: 선택 스테이지 삭제")));

        // ㄹ 완료 가능 횟수 (포인트로 대체/확장 가능) → 여기서는 내부 메타값으로 저장
        inv.setItem(20, icon(Material.REPEATER, "§f완료 가능 횟수", List.of("§7좌클릭: 숫자 입력", "§7현재: §e무제한(내부)")));
        // ㅍ 시작 설정
        inv.setItem(21, icon(Material.LEVER, "§f시작 설정", List.of("§7좌클릭: 토글", getStartModeLore(p))));
        // ㅊ 쿨타임
        inv.setItem(22, icon(Material.CLOCK, "§f쿨타임: §e" + def.getCooldown() + "s", List.of("§7좌클릭: 초 단위 숫자 입력")));

        // ㅃ 삭제
        inv.setItem(23, icon(Material.LAVA_BUCKET, "§c퀘스트 삭제", List.of("§7좌클릭: 확인 창")));

        // 네비게이션
        inv.setItem(45, icon(Material.ARROW, "§f이전 페이지", null));
        inv.setItem(49, icon(Material.BARRIER, "§f닫기", null));
        inv.setItem(53, icon(Material.ARROW, "§f다음 페이지", null));

        plugin.gui().sound(p, "open");
        p.openInventory(inv);
    }

    private String getStartModeLore(Player p) {
        Object v = plugin.gui().getSession(p, "start_mode");
        String mode = v == null ? "자동" : v.toString();
        return "§7현재: §e" + mode + " §8(자동/수동/NPC우클릭/취소불가/재수령불가)";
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

    private String extractId(Inventory inv) {
        if (!(inv.getHolder() instanceof GuiHolder gh)) return null;
        String id = gh.id();
        if (id == null || !id.startsWith("Q_EDIT:")) return null;
        return id.substring("Q_EDIT:".length());
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("Q_EDIT:")) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        // 아이콘 칸(12)만 드랍 허용(드래그 투드롭), 나머지 금지
        if (e.getRawSlot() != 12) e.setCancelled(true);

        String qid = extractId(e.getInventory());
        if (qid == null) return;
        QuestDefinition def = plugin.repo().get(qid);
        if (def == null) return;

        int slot = e.getRawSlot();

        if (slot == 10 && e.getClick().isLeftClick()) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "퀘스트 이름을 입력하세요", (pp, text) -> {
                def.setName(text == null ? def.getName() : text);
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, def.getId()));
            });
            return;
        }
        if (slot == 11 && e.getClick().isLeftClick()) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "로어를 입력하세요 (| 로 줄바꿈)", (pp, text) -> {
                List<String> lore = new ArrayList<>();
                if (text != null && !text.isBlank()) lore.addAll(Arrays.asList(text.split("\\|")));
                def.setLore(lore);
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, def.getId()));
            });
            return;
        }
        if (slot == 12) {
            // 아이콘 드래그 투드롭 반영
            if (e.getAction() == InventoryAction.PLACE_ALL || e.getAction() == InventoryAction.SWAP_WITH_CURSOR || e.getAction() == InventoryAction.PLACE_ONE || e.getAction() == InventoryAction.PLACE_SOME) {
                ItemStack cursor = e.getCursor();
                if (cursor != null && cursor.getType() != Material.AIR) {
                    def.setIcon(cursor.getType());
                    // 커스텀 모델 데이터가 있다면 반영
                    if (cursor.hasItemMeta() && cursor.getItemMeta().hasCustomModelData())
                        def.setModelData(cursor.getItemMeta().getCustomModelData());
                    plugin.repo().save(def);
                    Bukkit.getScheduler().runTask(plugin, () -> open((Player)e.getWhoClicked(), def.getId()));
                }
            }
            return;
        }
        if (slot == 13 && e.getClick().isLeftClick()) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "CustomModelData 숫자 입력", (pp, text) -> {
                try { def.setModelData(Math.max(0, Integer.parseInt(text))); } catch (Exception ignored) {}
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, def.getId()));
            });
            return;
        }
        if (slot == 14) {
            // 스테이지 편집으로
            Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, def.getId()));
            return;
        }
        if (slot == 20 && e.getClick().isLeftClick()) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "완료 가능 횟수 (숫자, -1=무제한)", (pp, text) -> {
                // 내부적으로 session에 임시저장 (확장 포인트)
                plugin.gui().putSession(pp, "complete_limit:" + def.getId(), text == null ? "-1" : text.trim());
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, def.getId()));
            });
            return;
        }
        if (slot == 21 && e.getClick().isLeftClick()) {
            // 시작 설정 토글
            String[] modes = {"자동", "수동", "NPC우클릭", "취소불가", "재수령불가"};
            Object v = plugin.gui().getSession(p, "start_mode");
            String cur = v == null ? "자동" : v.toString();
            int i = 0; for (; i < modes.length; i++) if (modes[i].equals(cur)) break;
            i = (i + 1) % modes.length;
            plugin.gui().putSession(p, "start_mode", modes[i]);
            open(p, def.getId());
            plugin.gui().sound(p, "edit");
            return;
        }
        if (slot == 22 && e.getClick().isLeftClick()) {
            p.closeInventory();
            StageEditListener.ChatInput.await(plugin, p, "쿨타임(초) 숫자 입력", (pp, text) -> {
                try { def.setCooldown(Math.max(0, Integer.parseInt(text))); } catch (Exception ignored) {}
                plugin.repo().save(def);
                Bukkit.getScheduler().runTask(plugin, () -> open(pp, def.getId()));
            });
            return;
        }
        if (slot == 23 && e.getClick().isLeftClick()) {
            // 삭제 확인 → trash/quests/<id>/quest(#).yml 이동
            plugin.gui().confirm().open(p, "§c퀘스트 삭제: " + def.getId() + " ?", new ConfirmMenu.Handler() {
                @Override public void onYes(Player pp) {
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
                @Override public void onNo(Player pp) {}
            });
            return;
        }

        if (slot == 45) { plugin.gui().sound(p, "page"); return; }
        if (slot == 49) { p.closeInventory(); return; }
        if (slot == 53) { plugin.gui().sound(p, "page"); return; }
    }

    private File unique(File dir, String base, String ext) {
        int i = 0;
        while (true) {
            File f = new File(dir, base + (i == 0 ? "" : "(" + i + ")") + "." + ext);
            if (!f.exists()) return f;
            i++;
        }
    }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (gh.id() == null || !gh.id().startsWith("Q_EDIT:")) return;
        // 아이콘 슬롯 외 드래그 금지
        e.setCancelled(true);
    }
    public void click(Player p, Inventory inv, int slot, ClickType type) {
        InventoryClickEvent dummy = null;
    }
}
