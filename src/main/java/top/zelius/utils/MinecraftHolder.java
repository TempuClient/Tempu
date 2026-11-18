package top.zelius.utils;

import net.minecraft.client.Minecraft;

/** Single access point to the {@link Minecraft} instance, meant to be imported statically. */
public final class MinecraftHolder {

	public static final Minecraft mc = Minecraft.getMinecraft();

	private MinecraftHolder() {
	}
}
