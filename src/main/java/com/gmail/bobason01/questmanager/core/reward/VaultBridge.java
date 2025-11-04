package com.gmail.bobason01.questmanager.core.reward;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * VaultBridge
 * Optional economy bridge. Works if Vault is present.
 */
public final class VaultBridge {

    private Economy econ;

    public VaultBridge(QuestManagerPlugin plugin) {
        try {
            RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) econ = rsp.getProvider();
        } catch (Throwable ignored) {}
    }

    public boolean isAvailable() {
        return econ != null;
    }

    public boolean deposit(Player player, double amount) {
        if (econ == null) return false;
        try {
            econ.depositPlayer(player, amount);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
