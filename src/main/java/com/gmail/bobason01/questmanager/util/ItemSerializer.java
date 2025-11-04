package com.gmail.bobason01.questmanager.util;

import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

public final class ItemSerializer {
    private ItemSerializer() {}
    public static String toBase64(ItemStack item) {
        try {
            ByteArrayOutputStream bout = new ByteArrayOutputStream();
            try (BukkitObjectOutputStream out = new BukkitObjectOutputStream(bout)) {
                out.writeObject(item);
            }
            return Base64.getEncoder().encodeToString(bout.toByteArray());
        } catch (Exception e) {
            return "";
        }
    }
    public static ItemStack fromBase64(String b64) {
        try {
            byte[] data = Base64.getDecoder().decode(b64);
            try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(data))) {
                Object o = in.readObject();
                return (ItemStack) o;
            }
        } catch (Exception e) {
            return null;
        }
    }
}
