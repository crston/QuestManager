package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.Map;

/**
 * CustomEventMenu
 * - 스테이지의 커스텀 이벤트 설정 화면
 * - 키/연산자/값 등을 채팅 입력으로 지정 가능
 * - TPS 친화형 GUI + 비동기 세션 저장 구조
 */
public final class CustomEventMenu {

    private final QuestManagerPlugin plugin;

    public CustomEventMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * 기본 열기
     */
    public void open(Player p) {
        openInternal(p, "CUSTOM_EVENT");
    }

    /**
     * 특정 퀘스트/스테이지 대상 열기
     */
    public void open(Player p, String questId, String stageId) {
        if (questId != null) plugin.gui().putSession(p, "evt_qid", questId);
        if (stageId != null) plugin.gui().putSession(p, "evt_target_stage", stageId);
        openInternal(p, "CUSTOM_EVENT");
    }

    /**
     * 초기값 지정 버전
     */
    public void open(Player p, String questId, String stageId, Map<String, String> initialValues) {
        if (questId != null) plugin.gui().putSession(p, "evt_qid", questId);
        if (stageId != null) plugin.gui().putSession(p, "evt_target_stage", stageId);
        if (initialValues != null) plugin.gui().putSession(p, "custom_event_initial", initialValues);
        openInternal(p, "CUSTOM_EVENT");
    }

    /**
     * 내부 렌더링
     */
    private void openInternal(Player p, String holderId) {
        Inventory inv = Bukkit.createInventory(new GuiHolder(holderId), 54, "§dCustom Event");
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.setDisplayName(" ");
        glass.setItemMeta(gm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);

        inv.setItem(10, create(Material.NAME_TAG, "§f키 추가/수정", Collections.singletonList("§7클릭 후 채팅으로 입력")));
        inv.setItem(12, create(Material.REPEATER, "§f연산자 순환", Collections.singletonList("§7클릭으로 전환")));
        inv.setItem(14, create(Material.PAPER, "§f비교값 입력", Collections.singletonList("§7클릭 후 채팅으로 입력")));
        inv.setItem(45, create(Material.ARROW, "§f뒤로가기", Collections.singletonList("§7클릭: EVENT_DETAIL로")));
        inv.setItem(49, create(Material.EMERALD_BLOCK, "§a저장", Collections.singletonList("§7클릭: 커스텀 이벤트 저장")));

        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    private ItemStack create(Material mat, String name, java.util.List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    /**
     * 클릭 처리기
     * GuiClickListener에서 호출됨
     */
    public void click(Player p, String questId, String stageId, int slot, ClickType type) {
        if (p == null) return;
        switch (slot) {
            case 10 -> {
                plugin.gui().chat().await(p, "custom_key", text -> {
                    if (text != null && !text.isBlank()) {
                        plugin.gui().putSession(p, "custom_event_key", text.trim());
                        p.sendMessage("§a키 설정됨: §f" + text);
                    }
                    Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, stageId));
                });
            }
            case 12 -> {
                // 연산자 순환: equals -> contains -> greater -> less ...
                String prev = (String) plugin.gui().getSession(p, "custom_event_operator");
                String next;
                if (prev == null || prev.equalsIgnoreCase("equals")) next = "contains";
                else if (prev.equalsIgnoreCase("contains")) next = "greater";
                else if (prev.equalsIgnoreCase("greater")) next = "less";
                else next = "equals";
                plugin.gui().putSession(p, "custom_event_operator", next);
                p.sendMessage("§f연산자 변경: §a" + next);
                Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, stageId));
            }
            case 14 -> {
                plugin.gui().chat().await(p, "custom_value", text -> {
                    if (text != null && !text.isBlank()) {
                        plugin.gui().putSession(p, "custom_event_value", text.trim());
                        p.sendMessage("§a값 설정됨: §f" + text);
                    }
                    Bukkit.getScheduler().runTask(plugin, () -> open(p, questId, stageId));
                });
            }
            case 45 -> {
                // 돌아가기
                Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, questId));
            }
            case 49 -> {
                String key = (String) plugin.gui().getSession(p, "custom_event_key");
                String op = (String) plugin.gui().getSession(p, "custom_event_operator");
                String val = (String) plugin.gui().getSession(p, "custom_event_value");
                p.sendMessage("§a[저장됨] §fKey: " + key + " §7Op: " + op + " §7Val: " + val);
                plugin.repo().saveAsync(plugin.repo().get(questId));
                Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, questId));
            }
        }
    }
}
