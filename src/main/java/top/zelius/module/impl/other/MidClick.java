package top.zelius.module.impl.other;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import top.zelius.Tempu;
import top.zelius.command.CommandOutput;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.other.MouseEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.utils.player.FriendUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

@ModuleInfo(name = "Midclick", category = Category.Other)
public class MidClick extends Module {

    private AtomicBoolean x = new AtomicBoolean(false);
    private AtomicInteger prevSlot = new AtomicInteger(0);
    private Robot bot;
    private AtomicInteger pearlEvent = new AtomicInteger(4);
    private ModeValue mode = new ModeValue("Mode", "Add/Remove friend", "Add/Remove friend", "Throw pearl");
    private ExecutorService executorService = Executors.newSingleThreadExecutor();

    public MidClick() {
        this.registerSetting(mode);
    }

    @Override
    public void onEnable() {
        try {
            this.bot = new Robot();
        } catch (AWTException x) {
            this.disable();
        }
    }

    @EventLink
    public void onMouse(MouseEvent e) {
        if (mc.currentScreen != null)
            return;

        if (pearlEvent.get() < 4) {
            if (pearlEvent.get() == 3)
                mc.thePlayer.inventory.currentItem = prevSlot.get();
            pearlEvent.incrementAndGet();
        }

        if (!x.get() && e.getButton() == 2) {
            if (mode.is("Add/Remove friend") && mc.objectMouseOver.entityHit instanceof EntityPlayer) {
                EntityPlayer playerHit = (EntityPlayer) mc.objectMouseOver.entityHit;
                if (!FriendUtil.isAFriend(playerHit)) {
                    FriendUtil.addFriend(playerHit);
                    if (Tempu.instance.getHudConfig() != null) {
                        Tempu.instance.getHudConfig().saveHud();
                    }
                    CommandOutput.success("Added " + EnumChatFormatting.WHITE + playerHit.getName() + EnumChatFormatting.GREEN + " to your friends.");
                } else {
                    FriendUtil.removeFriend(playerHit);
                    if (Tempu.instance.getHudConfig() != null) {
                        Tempu.instance.getHudConfig().saveHud();
                    }
                    CommandOutput.success("Removed " + EnumChatFormatting.WHITE + playerHit.getName() + EnumChatFormatting.GREEN + " from your friends.");
                }
            }

            if (mode.is("Throw pearl")) {
                for (int s = 0; s <= 8; s++) {
                    ItemStack item = mc.thePlayer.inventory.getStackInSlot(s);
                    if (item != null && item.getItem() instanceof ItemEnderPearl) {
                        prevSlot.set(mc.thePlayer.inventory.currentItem);
                        mc.thePlayer.inventory.currentItem = s;
                        executorService.execute(() -> {
                            bot.mousePress(InputEvent.BUTTON3_MASK);
                            bot.mouseRelease(InputEvent.BUTTON3_MASK);
                        });
                        pearlEvent.set(0);
                        x.set(true);
                        return;
                    }
                }
            }
        }
        x.set(e.getButton() == 2);
    }
}