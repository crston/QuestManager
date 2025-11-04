package com.gmail.bobason01.questmanager.gui.event;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.quest.QuestStage;
import com.gmail.bobason01.questmanager.gui.ChatInput;
import com.gmail.bobason01.questmanager.gui.GuiHolder;
import com.gmail.bobason01.questmanager.gui.GuiManager;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CustomEventMenu
 * - 커스텀 이벤트 GUI
 * - 이름과 트리거 키를 채팅 입력으로 받음
 * - 저장 시 스테이지 목록으로 복귀
 * - 돌아가기 시 이벤트 선택 메뉴로 복귀
 */
public final class CustomEventMenu implements Listener {

    private final QuestManagerPlugin plugin;
    private final GuiManager gui;
    private final Map<UUID, CustomEventData> session = new ConcurrentHashMap<>();

    public CustomEventMenu(QuestManagerPlugin plugin, GuiManager gui) {
        this.plugin = plugin;
        this.gui = gui;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /**
     * 커스텀 이벤트 GUI 열기
     */
    public void open(Player p, String questId, String stageId) {
        CustomEventData data = session.computeIfAbsent(p.getUniqueId(), k -> new CustomEventData());
        data.questId = questId;
        data.stageId = stageId;

        Inventory inv = Bukkit.createInventory(
                new GuiHolder("CUSTOM_EVENT"),
                27,
                "§b커스텀 이벤트 설정"
        );

        fill(inv, Material.GRAY_STAINED_GLASS_PANE);

        inv.setItem(11, icon(Material.PAPER, "§f이벤트 이름",
                List.of("§7현재: §a" + (data.name == null ? "none" : data.name),
                        "§e클릭하여 채팅 입력")));
        inv.setItem(13, icon(Material.NAME_TAG, "§f트리거 키",
                List.of("§7현재: §a" + (data.trigger == null ? "none" : data.trigger),
                        "§e클릭하여 채팅 입력")));
        inv.setItem(15, icon(Material.LIME_CONCRETE, "§a저장",
                List.of("§7현재 입력된 값 저장 후 스테이지로 돌아감")));
        inv.setItem(26, icon(Material.BARRIER, "§c돌아가기",
                List.of("§7저장하지 않고 이벤트 선택으로 돌아가기")));

        plugin.sound().play(p, "open");
        p.openInventory(inv);
    }

    /**
     * 인벤토리 클릭 이벤트 처리
     */
    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof GuiHolder gh)) return;
        if (!"CUSTOM_EVENT".equals(gh.id())) return;

        e.setCancelled(true);
        Player p = (Player) e.getWhoClicked();
        CustomEventData data = session.computeIfAbsent(p.getUniqueId(), k -> new CustomEventData());
        int slot = e.getRawSlot();

        switch (slot) {
            case 11 -> { // 이름 입력
                p.closeInventory();
                ChatInput.get().await(p, "§e커스텀 이벤트 이름을 입력하세요:", (pp, text) -> {
                    data.name = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, data.questId, data.stageId));
                });
            }
            case 13 -> { // 트리거 키 입력
                p.closeInventory();
                ChatInput.get().await(p, "§e트리거 키를 입력하세요:", (pp, text) -> {
                    data.trigger = (text == null || text.trim().isEmpty()) ? "none" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> open(pp, data.questId, data.stageId));
                });
            }
            case 15 -> { // 저장
                saveAndReturn(p, data);
            }
            case 26 -> { // 돌아가기
                plugin.sound().play(p, "back");
                Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.gui().eventSelector().open(p, data.questId, data.stageId)
                );
            }
        }
    }

    /**
     * 커스텀 이벤트 저장 및 스테이지로 복귀
     */
    private void saveAndReturn(Player p, CustomEventData data) {
        plugin.sound().play(p, "save");

        if (data.questId == null || data.stageId == null) {
            p.sendMessage("§c퀘스트 또는 스테이지 정보가 없습니다. 다시 시도하세요.");
            p.closeInventory();
            return;
        }

        QuestDefinition def = plugin.repo().get(data.questId);
        if (def == null) {
            p.sendMessage("§c존재하지 않는 퀘스트입니다: " + data.questId);
            return;
        }

        QuestStage st = def.getStage(data.stageId);
        if (st == null) {
            p.sendMessage("§c존재하지 않는 스테이지입니다: " + data.stageId);
            return;
        }

        // 커스텀 이벤트 저장
        st.setEvent("CUSTOM_EVENT:" + data.name + ":" + data.trigger);
        plugin.repo().save(def);

        p.sendMessage("§a커스텀 이벤트 저장 완료!");
        p.sendMessage(" §f이름: " + data.name);
        p.sendMessage(" §f트리거: " + data.trigger);

        // 스테이지 목록으로 복귀
        Bukkit.getScheduler().runTask(plugin, () -> plugin.gui().stage().open(p, data.questId));
    }

    /**
     * 드래그 방지
     */
    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof GuiHolder gh &&
                "CUSTOM_EVENT".equals(gh.id())) {
            e.setCancelled(true);
        }
    }

    /**
     * 인벤토리 채우기
     */
    private void fill(Inventory inv, Material mat) {
        ItemStack filler = new ItemStack(mat);
        ItemMeta im = filler.getItemMeta();
        im.setDisplayName(" ");
        filler.setItemMeta(im);
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }
    }

    /**
     * 아이콘 생성
     */
    private ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (lore != null) im.setLore(lore);
        it.setItemMeta(im);
        return it;
    }

    /**
     * 플레이어별 커스텀 이벤트 데이터
     */
    private static final class CustomEventData {
        String questId;
        String stageId;
        String name = "none";
        String trigger = "none";
    }
}
