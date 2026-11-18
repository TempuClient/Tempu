package top.zelius.command.commands;

import java.util.HashMap;
import java.util.List;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.command.CommandOutput;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.utils.network.PacketUtil;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.network.play.server.S2EPacketCloseWindow;
import net.minecraft.util.EnumChatFormatting;

public class GameCommand extends Command {

    private static final String[][] GAMES = {
            { "sw", "Skywars" }, { "tsw", "Team Skywars" }, { "tnt", "Tnt Tag" },
            { "bw", "Bedwars" }, { "pgames", "Party Games" }, { "arena", "Arenapvp" } };

    private HashMap<String, Item> hashMap = new HashMap<>();
    private boolean joining;
    private Item item;
    private int number;
    protected int delay;
    private int stage;
    private boolean foundItem;
    protected boolean foundGame;
    protected boolean foundLobby;

    public GameCommand() {
    	super("Game", "Auto-join a minigame lobby", "join", ".game <minigame|list> [lobby]");
        this.hashMap.put("sw", Items.bow);
        this.hashMap.put("tsw", Items.arrow);
        this.hashMap.put("bw", Items.bed);
        this.hashMap.put("tnt", Items.gunpowder);
        this.hashMap.put("pgames", Items.cake);
        this.hashMap.put("arena", Items.diamond_sword);
        Tempu.instance.getEventBus().register(this);
    }

    /**
     * Executes the game command based on the provided arguments.
     *
     * @param args The arguments for the command.
     */
    @Override
    public void onExecute(String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            showGames();
            return;
        }

        if (args.length < 2) {
            usage();
            return;
        }

        String gameName = args[0].toLowerCase();
        if (!this.hashMap.containsKey(gameName)) {
            error("Invalid game. Use " + EnumChatFormatting.WHITE + ".game list" + EnumChatFormatting.RED + ".");
            return;
        }

        if (!args[1].matches("\\d+") || Integer.parseInt(args[1]) == 0) {
            error("Invalid lobby number.");
            return;
        }

        startJoining(this.hashMap.get(gameName), Integer.parseInt(args[1]));
        warn("Trying to get you into " + EnumChatFormatting.WHITE + gameName + EnumChatFormatting.YELLOW
                + " lobby " + EnumChatFormatting.WHITE + args[1] + EnumChatFormatting.YELLOW + "... don't move.");
    }

    @EventLink
    public void onPacket(PacketEvent e) {
        if (PlayerUtil.inGame()) {
            if (e.getPacket() instanceof S08PacketPlayerPosLook)
                this.joining = false;
            if (this.stage == 2 && e.getPacket() instanceof S2DPacketOpenWindow)
                this.stage = 3;
            if (this.stage >= 3 && e.getPacket() instanceof S2EPacketCloseWindow)
                this.stage = 0;
        }
    }

    @EventLink
    public void onTick(TickEvent e) {
        if (PlayerUtil.inGame()) {

            if (mc.currentScreen instanceof GuiChat || PlayerUtil.isMoving()) {
                this.joining = false;
                return;
            }

            if (!this.joining)
                return;

            EntityPlayerSP player = mc.thePlayer;

            switch (this.stage) {

                case 0:
                    if (!this.foundItem && player.inventoryContainer.getSlot(36).getHasStack()) {
                        PacketUtil.sendPacket(new C08PacketPlayerBlockPlacement(player.getHeldItem()));
                        this.stage++;
                    }
                    break;
                case 1:
                    if (mc.currentScreen instanceof GuiContainer) {
                        GuiContainer container = (GuiContainer) mc.currentScreen;
                        List<ItemStack> inventory = container.inventorySlots.getInventory();
                        for (int i = 0; i < inventory.size(); i++) {
                            ItemStack slot = inventory.get(i);
                            if (slot != null)
                                if (slot.getItem() == this.item) {
                                    PacketUtil.sendPacket(new C0EPacketClickWindow(container.inventorySlots.windowId, i, 0, 0, slot, (short) 1));
                                    this.stage++;
                                    break;
                                }
                        }
                    }
                    break;
                case 3:
                    if (mc.currentScreen instanceof GuiContainer) {
                        GuiContainer container = (GuiContainer) mc.currentScreen;
                        List<ItemStack> inventory = container.inventorySlots.getInventory();
                        for (int i = 0; i < inventory.size(); i++) {
                            ItemStack slot = inventory.get(i);
                            if (slot != null)
                                if (slot.stackSize == this.number) {
                                    PacketUtil.sendPacket(new C0EPacketClickWindow(container.inventorySlots.windowId, i, 0, 0, slot, (short) 1));
                                    this.stage++;
                                    break;
                                }
                        }
                    }
                    break;
                case 4:
                    if (player.ticksExisted % 11 == 0)
                        this.stage = 3;
                    break;
            }
        }
    }

    private void showGames() {
        info("Available games:");
        for (String[] game : GAMES) {
            CommandOutput.raw(EnumChatFormatting.DARK_GRAY + " - " + EnumChatFormatting.WHITE + game[0]
                    + EnumChatFormatting.GRAY + " (" + game[1] + ")");
        }
    }

    /**
     * Starts the joining process for a game.
     *
     * @param name  The item associated with the game.
     * @param lobby The lobby number.
     */
    private void startJoining(Item name, int lobby) {
        joining = true;
        item = name;
        number = lobby;
        delay = 0;
        stage = 0;
        foundItem = foundGame = foundLobby = false;
    }
}
