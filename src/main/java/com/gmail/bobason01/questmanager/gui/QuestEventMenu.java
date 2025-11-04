package com.gmail.bobason01.questmanager.gui;

import com.gmail.bobason01.questmanager.gui.event.EventConfig;
import com.gmail.bobason01.questmanager.gui.event.Operator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class QuestEventMenu {
    private static final List<String> EVENT_POOL = Arrays.asList(
            "BLOCK_BREAK","BLOCK_PLACE","PLAYER_JOIN","PLAYER_QUIT","KILL_ENTITY","FISH_CATCH","INVENTORY_CLICK","INTERACT","MOVE","DAMAGE","DEATH","CRAFT","SMELT","CUSTOM_EVENT"
    );
    private static final Map<UUID, Session> sessions=new ConcurrentHashMap<>();
    public static void open(GuiManager gui, Player p, String questId, String stageId, int page, String query){
        Session s=sessions.computeIfAbsent(p.getUniqueId(), k->new Session());
        s.questId=questId; s.stageId=stageId; s.page=Math.max(0,page); s.query=query==null?"":query;
        List<String> list=gui.searchEvents(EVENT_POOL, s.query);
        boolean hasPrev=s.page>0;
        boolean hasNext=s.page*21+21<list.size();
        Inventory inv= Bukkit.createInventory(new GuiHolder("EVENT_LIST"),54, "§bEvents");
        gui.fill(inv, gui.glass(true));
        for(int r=1;r<=3;r++) for(int c=1;c<=7;c++) inv.setItem(r*9+c, new ItemStack(Material.AIR));
        int start=s.page*21;
        int idx=0;
        for(int i=start;i<Math.min(start+21, list.size());i++){
            String ev=list.get(i);
            Material mat=ev.equals("CUSTOM_EVENT")?Material.NETHER_STAR:Material.REDSTONE_TORCH;
            inv.setItem(9+1+idx+ (idx/7)*2, gui.icon(mat, "§f"+ev, Arrays.asList("§7클릭하여 설정")));
            idx++;
        }
        inv.setItem(45, hasPrev?gui.icon(Material.ARROW,"§f이전 페이지",null):gui.icon(Material.GRAY_DYE,"§7이전 페이지",null));
        inv.setItem(49, gui.icon(Material.NAME_TAG,"§f검색", Arrays.asList("§7클릭 후 채팅으로 입력")));
        inv.setItem(53, hasNext?gui.icon(Material.ARROW,"§f다음 페이지",null):gui.icon(Material.GRAY_DYE,"§7다음 페이지",null));
        p.openInventory(inv);
    }
    public static void openDetail(GuiManager gui, Player p, EventConfig cfg){
        Session s=sessions.computeIfAbsent(p.getUniqueId(), k->new Session());
        if(cfg!=null) s.config=cfg.copy();
        if(s.config==null){
            s.config=new EventConfig();
            s.config.eventName="BLOCK_BREAK";
            s.config.checkKey="STONE";
            s.config.operator= Operator.EQ;
            s.config.valueRaw="1";
            s.config.custom=false;
            s.config.basis=Basis.SELF;
            s.config.actionbar="none";
            s.config.titlemsg="none";
        }
        Inventory inv=Bukkit.createInventory(new GuiHolder("EVENT_DETAIL"),54,"§bEvent Detail");
        gui.fill(inv, gui.glass(true));
        inv.setItem(10, gui.icon(Material.BEACON, "§f1. 이벤트 이름: §a"+s.config.eventName, Arrays.asList("§7클릭하여 목록으로")));
        inv.setItem(12, gui.icon(Material.OAK_SIGN, "§f2. 조건 대상: §a"+s.config.checkKey, Arrays.asList("§7클릭 후 채팅 입력")));
        ItemStack it = s.config.operator.icon();
        ItemMeta im = it.getItemMeta();
        im.setDisplayName("§f3. 연산자: §a" + s.config.operator.sym());
        im.setLore(Arrays.asList("§7클릭하여 순환"));
        it.setItemMeta(im);
        inv.setItem(14, it);
        inv.setItem(16, gui.icon(Material.WRITABLE_BOOK, "§f4. 비교 값: §a"+s.config.valueRaw, Arrays.asList("§7클릭 후 채팅 입력")));
        inv.setItem(28, gui.icon(Material.NETHER_STAR, "§f5. 커스텀 이벤트 메뉴", Arrays.asList(s.config.custom?"§a활성화":"§7비활성")));
        inv.setItem(30, gui.icon(Material.COMPASS, "§f6. 기준: §a"+s.config.basis.name(), Arrays.asList("§7클릭하여 순환")));
        inv.setItem(32, gui.icon(Material.ENDER_EYE, "§f7. 진행 액션바: §a"+s.config.actionbar, Arrays.asList("§7클릭 후 채팅 입력","§7기본: none")));
        inv.setItem(34, gui.icon(Material.DRAGON_HEAD, "§f8. 진행 타이틀: §a"+s.config.titlemsg, Arrays.asList("§7클릭 후 채팅 입력","§7기본: none")));
        inv.setItem(49, gui.icon(Material.LIME_CONCRETE, "§f저장", Arrays.asList("§7클릭하여 적용")));
        inv.setItem(45, gui.icon(Material.ARROW, "§f뒤로", null));
        p.openInventory(inv);
    }
    public static void setEventAndOpenDetail(GuiManager gui, Player p, String eventName){
        Session s=sessions.computeIfAbsent(p.getUniqueId(), k->new Session());
        if(s.config==null) s.config=new EventConfig();
        s.config.eventName=eventName;
        s.config.custom="CUSTOM_EVENT".equalsIgnoreCase(eventName);
        openDetail(gui,p,null);
    }
    public static Session session(Player p){ return sessions.get(p.getUniqueId()); }
    public static final class Session{
        public String questId;
        public String stageId;
        public int page;
        public String query="";
        public EventConfig config;
    }
}
