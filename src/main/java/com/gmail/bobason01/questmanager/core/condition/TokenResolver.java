package com.gmail.bobason01.questmanager.core.condition;

import org.bukkit.entity.Player;

/**
 * TokenResolver
 * Resolves a token into a numeric value for condition evaluation.
 * Example tokens
 *   %player_level%
 *   %player_health%
 *   MATERIAL name, ex DIAMOND
 */
public interface TokenResolver {
    /**
     * Resolve a token to a numeric value.
     * Should return null if the token is not supported.
     */
    Double resolve(Player player, String token);
}
