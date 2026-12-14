package net.goldtreeservers.worldguardextraflags.wg;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Player#setWalkSpeed changes the movement_speed attribute, but the server sends a changed attribute to the
 * player only from the entity tracker, which runs only while the player is tracked by someone or stands in an
 * entity-ticking chunk. The walk-speed flag is applied inside PlayerTeleportEvent, so after a teleport to
 * unloaded chunks the client keeps the old speed until the destination chunks have loaded.
 *
 * This sends the player's own movement_speed attribute at once. It uses the Mojang-mapped server classes
 * (Paper 1.20.5+). On any other server it logs once and does nothing, so the normal sync still applies.
 */
public final class MovementSpeedSync
{
	private static volatile boolean unavailable;

	private static Method getHandle;
	private static Method getAttribute;
	private static Object movementSpeed;
	private static Field connection;
	private static Method send;
	private static Constructor<?> packetConstructor;

	private MovementSpeedSync()
	{
	}

	public static void send(Player player)
	{
		if (MovementSpeedSync.unavailable || !player.isOnline())
		{
			return;
		}

		try
		{
			synchronized (MovementSpeedSync.class)
			{
				if (MovementSpeedSync.getHandle == null)
				{
					Method getHandle = player.getClass().getMethod("getHandle");
					ClassLoader classLoader = getHandle.invoke(player).getClass().getClassLoader();

					Class<?> holderClass = Class.forName("net.minecraft.core.Holder", false, classLoader);
					Class<?> packetClass = Class.forName("net.minecraft.network.protocol.Packet", false, classLoader);

					MovementSpeedSync.movementSpeed = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes", true, classLoader).getField("MOVEMENT_SPEED").get(null);
					MovementSpeedSync.getAttribute = Class.forName("net.minecraft.world.entity.LivingEntity", false, classLoader).getMethod("getAttribute", holderClass);
					MovementSpeedSync.packetConstructor = Class.forName("net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket", false, classLoader).getConstructor(int.class, Collection.class);
					MovementSpeedSync.connection = Class.forName("net.minecraft.server.level.ServerPlayer", false, classLoader).getField("connection");
					MovementSpeedSync.send = MovementSpeedSync.connection.getType().getMethod("send", packetClass);
					MovementSpeedSync.getHandle = getHandle;
				}
			}

			Object handle = MovementSpeedSync.getHandle.invoke(player);
			Object attribute = MovementSpeedSync.getAttribute.invoke(handle, MovementSpeedSync.movementSpeed);
			Object connection = MovementSpeedSync.connection.get(handle);
			if (attribute == null || connection == null)
			{
				return;
			}

			MovementSpeedSync.send.invoke(connection, MovementSpeedSync.packetConstructor.newInstance(player.getEntityId(), Collections.singletonList(attribute)));
		}
		catch (Throwable e)
		{
			MovementSpeedSync.unavailable = true;

			Bukkit.getLogger().log(Level.INFO, "[WorldGuardExtraFlags] Immediate walk-speed sync is not available on this server, using the normal attribute sync: " + e);
		}
	}
}
