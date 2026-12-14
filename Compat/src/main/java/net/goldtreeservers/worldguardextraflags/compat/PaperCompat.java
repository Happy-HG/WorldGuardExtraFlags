package net.goldtreeservers.worldguardextraflags.compat;

import java.util.Collection;
import java.util.Collections;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

public final class PaperCompat {
	private PaperCompat() {}

	/**
	 * org.bukkit.potion.Potion was removed from the Bukkit API in 1.20.5. The give-effects flag gets the effects of a
	 * drunk potion from its base type instead (was Potion.fromItemStack(item).getEffects()).
	 */
	public static Collection<PotionEffect> potionEffects(ItemStack item) {
		ItemMeta meta = item == null ? null : item.getItemMeta();
		if (!(meta instanceof PotionMeta)) throw new IllegalArgumentException("not a potion: " + item);
		PotionType type = ((PotionMeta) meta).getBasePotionType();
		return type == null ? Collections.emptyList() : type.getPotionEffects();
	}
}
