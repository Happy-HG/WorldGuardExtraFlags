package net.goldtreeservers.worldguardextraflags.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

public final class PaperCompat {
	private PaperCompat() {}

	private static volatile boolean speedSyncBroken;
	private static Method speedGetHandle, speedGetAttribute, speedSend;
	private static Field speedConnection;
	private static Object speedHolder;
	private static Constructor<?> speedPacket;

	/**
	 * Player#setWalkSpeed also sets the movement_speed attribute, but the server sends a changed attribute only from the
	 * entity tracker, which runs only while another player tracks this player or the player's chunk is entity-ticking.
	 * WorldGuard runs the walk-speed handler inside PlayerTeleportEvent, so after a far teleport the client kept the old
	 * speed until the destination chunks had loaded. This sends the player's own movement_speed attribute at once
	 * (Mojang-mapped server classes, Paper 1.20.5+); the normal sync still follows later with the same value.
	 * Fail-open: on any reflection error it logs once and does nothing (old behaviour).
	 */
	public static void syncMovementSpeed(Player player) {
		if (speedSyncBroken || player == null || !player.isOnline()) return;
		try {
			synchronized (PaperCompat.class) {
				if (speedGetHandle == null) {
					Method getHandle = player.getClass().getMethod("getHandle");
					ClassLoader cl = getHandle.invoke(player).getClass().getClassLoader();
					Class<?> holder = Class.forName("net.minecraft.core.Holder", false, cl);
					Class<?> packet = Class.forName("net.minecraft.network.protocol.Packet", false, cl);
					speedHolder = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes", true, cl).getField("MOVEMENT_SPEED").get(null);
					speedGetAttribute = Class.forName("net.minecraft.world.entity.LivingEntity", false, cl).getMethod("getAttribute", holder);
					speedPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket", false, cl)
							.getConstructor(int.class, Collection.class);
					speedConnection = Class.forName("net.minecraft.server.level.ServerPlayer", false, cl).getField("connection");
					speedSend = speedConnection.getType().getMethod("send", packet);
					speedGetHandle = getHandle;
				}
			}
			Object handle = speedGetHandle.invoke(player);
			Object attribute = speedGetAttribute.invoke(handle, speedHolder);
			Object connection = speedConnection.get(handle);
			if (attribute == null || connection == null) return;
			speedSend.invoke(connection, speedPacket.newInstance(player.getEntityId(), Collections.singletonList(attribute)));
		} catch (Throwable t) {
			speedSyncBroken = true;
			Bukkit.getLogger().log(Level.WARNING, "[WorldGuardExtraFlags] immediate walk-speed sync disabled (falls back to the normal attribute sync): " + t, t);
		}
	}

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
