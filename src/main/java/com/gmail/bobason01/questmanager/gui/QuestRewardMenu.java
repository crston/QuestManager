package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import com.gmail.bobason01.questmanager.core.progress.QuestProgress;
import com.gmail.bobason01.questmanager.core.quest.QuestDefinition;
import com.gmail.bobason01.questmanager.core.reward.RewardExecutor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QuestRewardMenu
 * - 플레이어가 수령 가능한 퀘스트 보상 목록 GUI
 * - QuestDefinition / QuestProgress 연동
 * - RewardEditorMenu 등에서 돌아가기 시에도 사용 가능
 */
public final class QuestRewardMenu {

    private static final int SIZE = 54;
    private static final int BACK_SLOT = 49;
    private static final int[] CONTENT_SLOTS = {
            11, 12, 13, 14, 15, 16, 17,
            20, 21, 22, 23, 24, 25, 26,
            29, 30, 31, 32, 33, 34, 35
    };

    private final QuestManagerPlugin plugin;
    private final Map<UUID, List<QuestDefinition>> completedCache = new ConcurrentHashMap<>();

    public QuestRewardMenu(QuestManagerPlugin plugin) {
        this.plugin = plugin;
    }

    /** ✅ 일반적인 보상 수령 GUI 열기 */
    public void open(Player p) {
        open(p, null);
    }

    /** ✅ 특정 퀘스트로부터 돌아온 경우에도 동작 */
    public void open(Player p, String questId) {
        UUID uuid = p.getUniqueId();
        List<QuestDefinition> list = loadCompletedReady(p);

        String title = questId == null
                ? "§6획득 가능한 퀘스트 보상"
                : "§6보상 목록 §7| §f" + questId;
        Inventory inv = Bukkit.createInventory(new GuiHolder("REWARD:" + uuid), SIZE, title);
        ((GuiHolder) inv.getHolder()).setInventory(inv);

        plugin.gui().fill(inv, plugin.gui().getStatic("decor.disabled"));

        int idx = 0;
        for (QuestDefinition def : list) {
            if (idx >= CONTENT_SLOTS.length) break;
            inv.setItem(CONTENT_SLOTS[idx++], buildIcon(def));
        }

        ItemStack back = new ItemStack(Material.BARRIER);
        ItemMeta bm = back.getItemMeta();
        bm.setDisplayName("§c돌아가기");
        back.setItemMeta(bm);
        inv.setItem(BACK_SLOT, back);

        p.openInventory(inv);
        plugin.sound().play(p, "open");
    }

    /** ✅ 클릭 처리 */
    public void click(Player p, int slot) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) return;
        if (!holder.getType().startsWith("REWARD:")) return;

        // 돌아가기 버튼
        if (slot == BACK_SLOT) {
            // 보상 편집 중이던 퀘스트가 있다면 그쪽으로 복귀
            Object sessionQuest = plugin.gui().getSession(p, "reward_back_target");
            if (sessionQuest instanceof String qid && !qid.isBlank()) {
                plugin.gui().stage().open(p, qid);
                return;
            }
            plugin.gui().openMain(p);
            return;
        }

        List<QuestDefinition> list = completedCache.get(p.getUniqueId());
        if (list == null) {
            open(p);
            return;
        }

        int idx = indexFromSlot(slot);
        if (idx < 0 || idx >= list.size()) return;

        QuestDefinition def = list.get(idx);
        Bukkit.getScheduler().runTask(plugin, () -> {
            RewardExecutor.execute(p, def.getAllRewardSets());
            plugin.progress().getOrCreate(p.getUniqueId(), def.getId()).complete();
            open(p);
        });
    }

    /** 완료 후 수령 가능한 퀘스트 로드 */
    private List<QuestDefinition> loadCompletedReady(Player p) {
        Collection<QuestDefinition> all = plugin.core().all();
        UUID uid = p.getUniqueId();
        List<QuestDefinition> ready = new ArrayList<>(16);
        for (QuestDefinition def : all) {
            QuestProgress prog = plugin.progress().getOrCreate(uid, def.getId());
            if (prog.isCompleted() && !prog.isActive()) ready.add(def);
        }
        ready.sort(Comparator.comparing(QuestDefinition::getName).thenComparing(QuestDefinition::getId));
        completedCache.put(uid, ready);
        return ready;
    }

    /** 아이콘 생성 */
    private ItemStack buildIcon(QuestDefinition def) {
        ItemStack item = new ItemStack(def.getIcon() == null ? Material.BOOK : def.getIcon());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e" + def.getName());
        List<String> lore = new ArrayList<>();
        lore.add("§7ID: §f" + def.getId());
        if (def.getLore() != null && !def.getLore().isEmpty()) lore.addAll(def.getLore());
        lore.add("");
        lore.add("§a좌클릭: 보상 받기");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private int indexFromSlot(int slot) {
        for (int i = 0; i < CONTENT_SLOTS.length; i++) if (CONTENT_SLOTS[i] == slot) return i;
        return -1;
    }
}
