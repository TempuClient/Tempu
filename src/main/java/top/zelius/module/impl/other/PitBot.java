package top.zelius.module.impl.other;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.DisconnectionEvent;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.DescValue;
import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;
import top.zelius.utils.player.FriendUtil;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ScreenShotHelper;


@ModuleInfo(name = "PitBot", category = Category.Other)
public class PitBot extends Module {

	private enum Phase {
		WALKING, FALLING, FIGHTING, GAPPING, WAITING, PANIC
	}

	/* ------------------------------------------------------------ ajustes */

	private final DescValue info = new DescValue("AFK combat bot for Pit. Stop it with ESC or the module key.");
	private final SliderValue aimReach = new SliderValue("Aim Reach", 35, 5, 60, 1);
	private final SliderValue attackReach = new SliderValue("Attack Reach", 4, 3, 6, 0.1);
	private final SliderValue yawSmooth = new SliderValue("Yaw Smoothness", 7.9, 1, 9.9, 0.1);
	private final SliderValue pitchSmooth = new SliderValue("Pitch Smoothness", 9, 1, 9.9, 0.1);
	private final SliderValue jumpChance = new SliderValue("Jump Chance %", 2, 0, 20, 1);
	private final SliderValue strafeChance = new SliderValue("Strafe Chance %", 2, 0, 20, 1);
	private final DoubleSliderValue cps = new DoubleSliderValue("Attack CPS", 16, 19, 1, 40, 1);
	private final SliderValue critChance = new SliderValue("Crit Chance %", 85, 0, 100, 5);
	private final BooleanValue critJump = new BooleanValue("Crit Jumps", true);
	private final SliderValue switchDelayMs = new SliderValue("Switch Reaction ms", 150, 0, 500, 10);
	private final SliderValue switchSmoothMs = new SliderValue("Switch Smooth ms", 850, 0, 2000, 50);
	private final SliderValue switchCooldownMs = new SliderValue("Switch Cooldown ms", 900, 0, 3000, 100);
	private final SliderValue sprintReset = new SliderValue("Sprint Reset Ticks", 50, 10, 200, 5);
	private final SliderValue waitChance = new SliderValue("Wait After Respawn %", 30, 0, 100, 5);
	private final SliderValue switchMargin = new SliderValue("Target Switch Margin", 1, 0, 5, 0.5);
	private final SliderValue skipAim = new SliderValue("Skip Aim Distance", 1, 0, 4, 0.5);
	private final SliderValue sessionMinutes = new SliderValue("Session Minutes", 20, 5, 120, 5);
	private final SliderValue maxCollided = new SliderValue("Max Collided Ticks", 160, 40, 400, 10);
	private final SliderValue eventMaxMinutes = new SliderValue("Major Event Max Minutes", 10, 3, 30, 1);
	private final SliderValue patrolRadius = new SliderValue("Patrol Radius", 10, 3, 30, 1);
	private final SliderValue leashDistance = new SliderValue("Leash Distance", 30, 10, 80, 1);
	private final BooleanValue patrol = new BooleanValue("Patrol Middle", true);
	private final BooleanValue lowestHealth = new BooleanValue("Target Low Health", true);
	private final SliderValue lowHealthHearts = new SliderValue("Low Health Hearts", 4, 1, 10, 0.5);
	private final BooleanValue waitMajorEvent = new BooleanValue("No Patrol On Major Event", true);
	private final BooleanValue visibleOnly = new BooleanValue("Visible Targets Only", true);
	private final BooleanValue quitOnIssue = new BooleanValue("Quit On Issue", false);
	private final BooleanValue screenshots = new BooleanValue("Screenshots", false);
	private final BooleanValue overlay = new BooleanValue("Stats Overlay", true);

	/* ------------------------------------------------------------ estado */

	private static final int GHEAD_DELAY = 50;

	private final Random random = new Random();
	private final List<Task> tasks = new ArrayList<>();
	private final AtomicInteger newMentions = new AtomicInteger();
	private final Queue<Boolean> eventSignals = new ConcurrentLinkedQueue<>();

	private Phase phase = Phase.WALKING;
	private BlockPos center;
	private EntityPlayer target;
	private EntityPlayer cachedNewTarget;
	private double[] ranvals;
	private int phasetick;
	private int loop;
	private int waitticks;
	private int screenshotticks;
	private int mentions;
	private int tickscolided;
	private int sametargetticks;
	private int randomsprintresticks;
	private int currentSession;
	private int gheadtickdelay;
	private int fallticks;
	private int spawny;
	private int spawnTries;
	private int recoveries;
	private int recoverTicks;
	private int stuckCheck;
	private double stuckX;
	private double stuckZ;
	private volatile boolean stopRequested;
	private boolean sessionpause;
	private boolean abortEnable;
	private boolean sprintResetting;
	private boolean majorEvent;
	private long eventStart;
	private long session;

	private static final double HOME_X = 0.5;
	private static final double HOME_Z = 0.5;

	private boolean returning;
	private double waypointX = Double.NaN;
	private double waypointZ = Double.NaN;
	private int patrolPause;
	private int waypointTicks;
	private float idleYawGoal = Float.NaN;
	private float idlePitchGoal;

	private int wallTicks;
	private int wallReaction = 6;
	private int clearTicks;
	private int avoidDir;
	private float avoidOffset;

	private EntityPlayer aimTarget;
	private long aimSwitchStart;
	private long aimSwitchLen = 800L;
	private long aimReaction = 150L;
	private int groundTicks;
	private int critDelay = 2;
	private boolean critArmed = true;
	private long nextClick;
	private long critWaitStart;

	private static final int PANIC_WAIT_TICKS = 600;
	private static final int WALK_TIMEOUT_TICKS = 500;
	private static final int STUCK_CHECK_TICKS = 15;
	private static final int MAX_RECOVERIES = 6;
	private static final int MAX_SPAWN_TRIES = 2;
	private static final int GAP_TIMEOUT_TICKS = 120;
	private static final int PANIC_TRIES = 6;
	private static final int PANIC_STEP = 40;

	public PitBot() {
		this.registerSetting(info, aimReach, attackReach, yawSmooth, pitchSmooth, jumpChance, strafeChance, cps,
				sprintReset, waitChance, switchMargin, skipAim, sessionMinutes, maxCollided, eventMaxMinutes,
				critJump, critChance, switchDelayMs, switchSmoothMs, switchCooldownMs, patrol, patrolRadius, leashDistance, lowestHealth, lowHealthHearts, waitMajorEvent, visibleOnly, quitOnIssue, screenshots, overlay);
	}

	/* ------------------------------------------------------------ on / off */

	@Override
	public void onEnable() {
		if (!PlayerUtil.inGame()) {
			abortEnable = true;
			return;
		}
		abortEnable = false;

		phase = Phase.WALKING;
		center = new BlockPos(0, mc.thePlayer.posY - 8, 0);
		ranvals = new double[] { random.nextInt(15), random.nextInt(15), random.nextInt(15), rand(0.5, 0.95),
				rand(0.85, 0.95) };
		session = System.currentTimeMillis();
		fallticks = (int) rand(5, 30);
		spawny = (int) mc.thePlayer.posY;
		sessionpause = false;
		randomsprintresticks = (int) rand(sprintReset.getInput() - 20, sprintReset.getInput() + 40);
		currentSession = sessionMinutes.getInputToInt();
		gheadtickdelay = GHEAD_DELAY;
		phasetick = 0;
		loop = 0;
		waitticks = 0;
		screenshotticks = 0;
		mentions = 0;
		tickscolided = 0;
		sametargetticks = 0;
		sprintResetting = false;
		majorEvent = false;
		eventStart = 0L;
		spawnTries = 0;
		recoveries = 0;
		recoverTicks = 0;
		stuckCheck = 0;
		stopRequested = false;
		resetMovementState();
		target = null;
		tasks.clear();
		eventSignals.clear();
		newMentions.set(0);

		mc.displayGuiScreen(new PitBotScreen(this));
		say("Bot ON");
	}

	@Override
	public void onDisable() {
		tasks.clear();
		eventSignals.clear();
		target = null;
		sprintResetting = false;
		majorEvent = false;
		if (mc.gameSettings != null) {
			stopWalking();
			setKey(mc.gameSettings.keyBindUseItem, false);
		}
		if (mc.currentScreen instanceof PitBotScreen) {
			mc.displayGuiScreen(null);
		}
		if (PlayerUtil.inGame()) {
			say("Bot OFF");
		}
	}

	@EventLink
	public void onDisconnect(DisconnectionEvent e) {
		if (isEnabled()) {
			// no tocar la GUI desde el hilo de red: se apaga en el siguiente tick
			stopRequested = true;
		}
	}

	/* ------------------------------------------------------------ eventos */

	@EventLink
	public void onTickPre(TickEvent.Pre e) {
		tick(true);
	}

	@EventLink
	public void onTickPost(TickEvent.Post e) {
		tick(false);
	}

	@EventLink
	public void onPacket(PacketEvent e) {
		final EntityPlayer self = mc.thePlayer;
			if (e.getPacket() instanceof S02PacketChat && self != null) {
			String msg = ((S02PacketChat) e.getPacket()).getChatComponent().getUnformattedText();
			if (msg.contains(self.getName())) {
				newMentions.incrementAndGet();
			}


			String up = msg.replaceAll("(?i)\u00a7[0-9A-FK-OR]", "").trim().toUpperCase();
			if (up.startsWith("MAJOR EVENT")) {
				eventSignals.add(!up.contains("ENDED"));
			}
		}
	}

	@EventLink
	public void onRender(RenderEvent e) {
		if (!PlayerUtil.inGame()) {
			return;
		}

		if (e.is3D()) {
			if (phase == Phase.FIGHTING && target != null && !mc.thePlayer.isDead
					&& !mc.thePlayer.isUsingItem()) {
				autoClick(attackReach.getInput());
			}
			return;
		}
		if (!e.is2D()) {
			return;
		}
		if (mc.currentScreen == null) {
			mc.displayGuiScreen(new PitBotScreen(this));
		}
		if (!overlay.isToggled()) {
			return;
		}

		ScaledResolution res = new ScaledResolution(mc);
		int x = 8;
		int y = res.getScaledHeight() / 2 - 25;
		int rgb = Theme.accent();
		String[] lines = { "PitBot", "Phase: " + phase, "Loop: " + loop,
				"Session: " + formatTime((int) ((System.currentTimeMillis() - session) / 1000)),
				"Mentions: " + mentions };
		for (int i = 0; i < lines.length; i++) {
			mc.fontRendererObj.drawString(lines[i], x, y + i * 10, i == 0 ? rgb : 0xFFFFFFFF, true);
		}
	}

	/* ------------------------------------------------------------ bucle principal */


	private void tick(boolean start) {
		if (abortEnable || stopRequested) {
			abortEnable = false;
			stopRequested = false;
			setToggled(false);
			return;
		}

		runTasks();

		if (!PlayerUtil.inGame()) {
			return;
		}
		if (mc.thePlayer.isDead) {
			setKey(mc.gameSettings.keyBindUseItem, false);
			return;
		}

		if (!start) {
			onUpdate();
		} else {
			int m = newMentions.getAndSet(0);
			if (m > 0) {
				mentions += m;
				say("You got mentioned in the chat!");
			}

			processEventSignals();

			if (phase != Phase.GAPPING) {
				releaseUse();
			}

			if (majorEvent && System.currentTimeMillis() - eventStart > eventMaxMinutes.getInputToInt() * 60000L) {
				majorEvent = false;
				say("Major event timeout, patrol resumed.");
			}

			if (mc.thePlayer.posY >= spawny && phasetick > 10 && phase != Phase.WALKING && phase != Phase.WAITING
					&& phase != Phase.PANIC) {
				onDeath();
				return;
			}
		}

		// tick() se llama en Pre y en Post: los contadores solo avanzan una vez por tick
		if (start) {
			phasetick++;
			if (gheadtickdelay > 0) {
				gheadtickdelay--;
			}
		}

		switch (phase) {
		case WAITING:
			waiting();
			break;
		case WALKING:
			walking(start);
			break;
		case FALLING:
			falling();
			break;
		case FIGHTING:
			fighting(start);
			break;
		case GAPPING:
			gapping(start);
			break;
		case PANIC:
			panicking(start);
			break;
		}
	}

	private void onDeath() {
		say("Bot died!");
		resetMovementState();
		stopWalking();
		sprintResetting = false;
		loop++;
		phasetick = 0;
		spawnTries = 0;
		sametargetticks = 0;
		fallticks = (int) rand(5, 20);
		target = null;
		ranvals = new double[] { random.nextInt(20), random.nextInt(30), random.nextInt(40), rand(0.5, 0.95),
				rand(0.85, 0.95) };
		center = new BlockPos(rand(-3, 3), mc.thePlayer.posY - rand(1, 10), rand(-3, 3));
		releaseUse();
		if (phase == Phase.GAPPING) {
			mc.thePlayer.inventory.currentItem = mc.thePlayer.inventory.currentItem % 8 + 1;
		}
		if (sessionpause) {
			pauseSession((int) rand(4500, 8000));
			return;
		}
		if (random.nextDouble() <= waitChance.getInput() / 100.0D) {
			waitticks = (int) rand(250, 500);
			setPhase(Phase.WAITING);
		} else {
			setPhase(Phase.WALKING);
		}
	}

	private void onUpdate() {
		screenshotticks++;
		if (screenshotticks > 1200) {
			if (screenshots.isToggled()) {
				takeScreenshot();
				say("Screenshot taken!");
			}
			screenshotticks = 0;
		}
		if (minutes((int) ((System.currentTimeMillis() - session) / 1000)) >= currentSession) {
			currentSession += sessionMinutes.getInputToInt();
			sessionpause = true;
		}
	}

	/* ------------------------------------------------------------ major event */

	private void processEventSignals() {
		Boolean s;
		while ((s = eventSignals.poll()) != null) {
			if (!waitMajorEvent.isToggled()) {
				continue;
			}
			if (s) {
				if (!majorEvent) {
					majorEvent = true;
					eventStart = System.currentTimeMillis();
					say("Major event detected, patrol disabled until it ends.");
				}
			} else if (majorEvent) {
				majorEvent = false;
				say("Major event ended, patrol resumed.");
			}
		}
	}

	/* ------------------------------------------------------------ fases */

	private void walking(boolean start) {
		if (start) {
			checkStuck();
		}

		if (recoverTicks > 0) {
			// mientras se desatasca no apunta al centro: sigue con el nuevo rumbo
			if (start) {
				recoverTicks--;
			}
		} else if (phasetick > ranvals[1] && mc.thePlayer.getDistanceSq(center) > 10) {
			float[] angles = fixedRotation(smoothRotations(aimRotations(center), ranvals[3], ranvals[4]),
					new float[] { mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch });
			mc.thePlayer.rotationYaw = angles[0];
			if (mc.thePlayer.onGround) {
				mc.thePlayer.rotationPitch = angles[1];
			}
		}

		if (phasetick > WALK_TIMEOUT_TICKS) {
			walkFailed();
			return;
		}

		if (phasetick == 15 + ranvals[0]) {
			setKey(mc.gameSettings.keyBindForward, true);
		} else if (phasetick == 40 + ranvals[1]) {
			setKey(mc.gameSettings.keyBindSprint, true);
		} else if (phasetick == 70 + ranvals[2]) {
			setKey(mc.gameSettings.keyBindJump, true);
		}

		if (mc.thePlayer.fallDistance > 10) {
			setKey(mc.gameSettings.keyBindJump, false);
			setPhase(Phase.FALLING);
		}
	}

	/** Cada STUCK_CHECK_TICKS comprueba que haya avanzado; si no, esta atascado. */
	private void checkStuck() {
		if (!isWalking() || recoverTicks > 0) {
			stuckCheck = 0;
			stuckX = mc.thePlayer.posX;
			stuckZ = mc.thePlayer.posZ;
			return;
		}
		if (++stuckCheck < STUCK_CHECK_TICKS) {
			return;
		}
		stuckCheck = 0;
		double moved = Math.hypot(mc.thePlayer.posX - stuckX, mc.thePlayer.posZ - stuckZ);
		stuckX = mc.thePlayer.posX;
		stuckZ = mc.thePlayer.posZ;

		if (moved < 1.0D && mc.thePlayer.fallDistance < 2F) {
			unstick();
		} else if (moved > 3.0D) {
			recoveries = 0;
		}
	}

	/** Gira hacia un lado, salta y camina un rato con ese rumbo antes de volver a apuntar al centro. */
	private void unstick() {
		if (++recoveries > MAX_RECOVERIES) {
			walkFailed();
			return;
		}
		turnBy((random.nextBoolean() ? 1 : -1) * (float) rand(60, 120));
		recoverTicks = (int) rand(12, 25);
		startWalking();
		setKey(mc.gameSettings.keyBindJump, true);
		schedule((long) rand(150, 300), () -> setKey(mc.gameSettings.keyBindJump, false));
	}

	private void turnBy(float degrees) {
		float[] f = fixedRotation(new float[] { mc.thePlayer.rotationYaw + degrees, mc.thePlayer.rotationPitch },
				new float[] { mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch });
		mc.thePlayer.rotationYaw = f[0];
	}

	/** No consiguio llegar al borde: primero /spawn (hasta MAX_SPAWN_TRIES veces), despues PANIC. */
	private void walkFailed() {
		stopWalking();
		recoveries = 0;
		recoverTicks = 0;
		if (spawnTries < MAX_SPAWN_TRIES) {
			spawnTries++;
			say("Stuck while walking, going back to spawn (" + spawnTries + "/" + MAX_SPAWN_TRIES + ").");
			spawnCommand();
		} else {
			say("Still stuck, panic mode.");
			setPhase(Phase.PANIC);
		}
	}

	private void waiting() {
		if (isWalking()) {
			stopWalking();
		}

		if (sessionpause && waitticks < phasetick) {
			mc.thePlayer.sendChatMessage("/play pit");
			sessionpause = false;
			waitticks = phasetick + 200;
			return;
		}

		if (waitticks < phasetick) {
			setPhase(Phase.WALKING);
		}
	}

	private void falling() {
		if (phasetick >= fallticks) {
			setPhase(Phase.FIGHTING);
		}
	}

	private void fighting(boolean start) {
		for (int slot = 8; slot >= 0; slot--) {
			ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
			if (stack == null) {
				continue;
			}
			if (isConsumable(stack) && mc.thePlayer.getHealth() != mc.thePlayer.getMaxHealth()
					&& gheadtickdelay == 0) {
				setPhase(Phase.GAPPING);
				mc.thePlayer.inventory.currentItem = slot;
				return;
			} else if (stack.getItem() instanceof ItemSword) {
				ItemStack held = mc.thePlayer.getHeldItem();
				if (held == null || !(held.getItem() instanceof ItemSword)) {
					mc.thePlayer.inventory.currentItem = slot;
					return;
				}
			}
		}

		int maxCol = maxCollided.getInputToInt();
		if (tickscolided == maxCol) {
			target = getTarget(aimReach.getInput(), attackReach.getInput(), target);
		} else if (tickscolided == maxCol * 2) {
			spawnCommand();
			tickscolided = 0;
		}
		if (mc.thePlayer.isCollidedHorizontally) {
			if (start) {
				tickscolided++;
			}
		} else {
			tickscolided = 0;
		}

		wallAvoidance(start);

		if (random.nextDouble() <= jumpChance.getInput() / 100.0D
				&& mc.thePlayer.onGround) {
			setKey(mc.gameSettings.keyBindJump, true);
			schedule(100, () -> setKey(mc.gameSettings.keyBindJump, false));
		}

		double strafe = strafeChance.getInput() / 100.0D;
		if (random.nextDouble() <= strafe) {
			final KeyBinding side = random.nextDouble() <= strafe / 2 ? mc.gameSettings.keyBindRight
					: mc.gameSettings.keyBindLeft;
			setKey(side, true);
			schedule((long) rand(200, 700), () -> setKey(side, false));
		}

		if (mc.thePlayer.isUsingItem()) {
			releaseUse();
			return;
		}

		double reach = aimReach.getInput();
		double attack = attackReach.getInput();

		if (target != null && (target.isDead || target.getHealth() <= 0
				|| mc.thePlayer.getDistanceToEntity(target) > reach
				|| (patrolActive() && distFromHome(target) > leashDistance.getInput()))) {
			target = null;
		}

		if (start || cachedNewTarget == null || cachedNewTarget.isDead) {
			cachedNewTarget = getTarget(reach, attack, null);
		}
		EntityPlayer newTarget = cachedNewTarget;
		if (target != null) {
			if (newTarget != null) {
				if (target == newTarget) {
					if (start) {
							sametargetticks++;
						}
				} else {
					sametargetticks = 0;
					float distNew = mc.thePlayer.getDistanceToEntity(newTarget);
					boolean closer = mc.thePlayer.getDistanceToEntity(target) > distNew + switchMargin.getInput();
					boolean lowerHp = lowestHealth.isToggled() && distNew <= attack
							&& isLowHealth(newTarget) && !isLowHealth(target);
					if (((closer || lowerHp) && System.currentTimeMillis() - aimSwitchStart > switchCooldownMs.getInput()) || target.isDead
							|| target.isInvisible()
							|| (distNew < attack && hasDiamondChestplate(target))) {
						target = newTarget;
					}
				}
			}
		} else {
			target = newTarget;
		}

		if (sametargetticks >= 500) {
			sametargetticks = 0;
			target = getTarget(reach, attack, target);
		}

		updateLeash();
		if (returning && target != null && mc.thePlayer.getDistanceToEntity(target) > attack) {
			target = null;
		}

		if (target == null) {
			if (patrolActive()) {
				patrol(start);
			} else {
				stopWalking();
			}
		} else {

			if (!sprintResetting && (!isWalking() || !mc.gameSettings.keyBindSprint.isKeyDown())) {
				startWalking();
			}
			if (mc.thePlayer.getDistanceToEntity(target) >= skipAim.getInput()) {
				aim(target, yawSmooth.getInput(), pitchSmooth.getInput());
			}
		}

		if (start && target != null) {
			critJump(attack);

			if (mc.thePlayer.getDistanceToEntity(target) <= attack && phasetick % randomsprintresticks == 0) {
				setKey(mc.gameSettings.keyBindForward, false);
				setKey(mc.gameSettings.keyBindSprint, false);
				sprintResetting = true;
				double sr = sprintReset.getInput();
				randomsprintresticks = Math.max(1, (int) rand(sr - 20, sr + 40));
				schedule(20, () -> {
					sprintResetting = false;
					if (phase == Phase.FIGHTING) {
						startWalking();
					}
				});
			}
		}
	}

	/* ------------------------------------------------------------ crits y autoclick */


	private void critJump(double attack) {
		if (!critJump.isToggled()) {
			return;
		}
		if (mc.thePlayer.onGround) {
			groundTicks++;
		} else {
			groundTicks = 0;
		}
		double dist = mc.thePlayer.getDistanceToEntity(target);
		if (dist <= attack + 1.5 && mc.thePlayer.onGround && groundTicks >= critDelay
				&& !mc.thePlayer.isInWater()) {
			setKey(mc.gameSettings.keyBindJump, true);
			schedule((long) rand(70, 140), () -> setKey(mc.gameSettings.keyBindJump, false));
			critDelay = (int) rand(1, 4);
			critArmed = random.nextDouble() < critChance.getInput() / 100.0D;
			groundTicks = 0;
		}
	}


	private void autoClick(double attack) {
		long now = System.currentTimeMillis();
		if (now < nextClick) {
			return;
		}


		Entity over = mc.objectMouseOver != null ? mc.objectMouseOver.entityHit : null;
		boolean hit = over instanceof EntityPlayer && !FriendUtil.isAFriend((EntityPlayer) over);

		double dist = mc.thePlayer.getDistanceToEntity(target);
		if (!hit && dist > attack + 1.0) {
			critWaitStart = 0L;
			return;
		}

		critWaitStart = 0L;

		mc.thePlayer.swingItem();
		if (hit) {
			mc.playerController.attackEntity(mc.thePlayer, over);
		}

		double minCps = Math.max(1, cps.getInputMinToInt());
		double maxCps = Math.max(minCps, cps.getInputMaxToInt());
		double cpsNow = rand(minCps, maxCps);
		double delay = 1000.0D / cpsNow * rand(0.85, 1.15);
		if (random.nextDouble() < 0.03) {
			delay += rand(60, 150);
		}
		nextClick = now + (long) delay;
	}

	private boolean canHit(EntityPlayer en, double reach) {
		if (!mc.thePlayer.canEntityBeSeen(en)) {
			return false;
		}
		Vec3 eye = mc.thePlayer.getPositionEyes(1.0F);
		Vec3 look = mc.thePlayer.getLook(1.0F);
		Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
		AxisAlignedBB box = en.getEntityBoundingBox().expand(0.1D, 0.1D, 0.1D);
		return box.isVecInside(eye) || box.calculateIntercept(eye, end) != null;
	}


	private double distFromHome(Entity e) {
		return Math.hypot(e.posX - HOME_X, e.posZ - HOME_Z);
	}

	private void resetMovementState() {
		returning = false;
		waypointX = Double.NaN;
		waypointZ = Double.NaN;
		patrolPause = 0;
		waypointTicks = 0;
		idleYawGoal = Float.NaN;
		idlePitchGoal = 0F;
		groundTicks = 0;
		critDelay = (int) rand(1, 4);
		critArmed = true;
		nextClick = 0L;
		critWaitStart = 0L;
		aimTarget = null;
		wallTicks = 0;
		wallReaction = (int) rand(4, 10);
		clearTicks = 0;
		avoidDir = 0;
		avoidOffset = 0F;
	}

	private void updateLeash() {
		if (!patrolActive()) {
			returning = false;
			return;
		}
		double d = distFromHome(mc.thePlayer);
		if (d > leashDistance.getInput()) {
			returning = true;
		} else if (d < patrolRadius.getInput()) {
			returning = false;
		}
	}


	private void patrol(boolean start) {
		double fromHome = distFromHome(mc.thePlayer);

		if (returning || fromHome > patrolRadius.getInput()) {
			waypointX = Double.NaN;
			waypointZ = Double.NaN;
			patrolPause = 0;
			idleYawGoal = Float.NaN;
			faceXZ(HOME_X, HOME_Z);
			if (!sprintResetting && (!isWalking() || !mc.gameSettings.keyBindSprint.isKeyDown())) {
				startWalking();
			}
			return;
		}

		if (patrolPause > 0) {
			if (start) {
				patrolPause--;
			}
			if (isWalking() || mc.gameSettings.keyBindSprint.isKeyDown()) {
				setKey(mc.gameSettings.keyBindForward, false);
				setKey(mc.gameSettings.keyBindSprint, false);
			}
			idleLook(start);
			return;
		}

		if (Double.isNaN(waypointX)) {
			double ang = rand(0, Math.PI * 2);
			double r = Math.sqrt(random.nextDouble()) * patrolRadius.getInput() * 0.8;
			waypointX = HOME_X + Math.cos(ang) * r;
			waypointZ = HOME_Z + Math.sin(ang) * r;
			waypointTicks = 0;
			idleYawGoal = Float.NaN;
		}
		if (start) {
			waypointTicks++;
		}

		double d = Math.hypot(waypointX - mc.thePlayer.posX, waypointZ - mc.thePlayer.posZ);
		if (d < 1.5 || waypointTicks > 300) {
			waypointX = Double.NaN;
			waypointZ = Double.NaN;
			patrolPause = (int) rand(20, 100);
			return;
		}

		faceXZ(waypointX, waypointZ);
		if (!sprintResetting && (!isWalking() || !mc.gameSettings.keyBindSprint.isKeyDown())) {
			startWalking();
		}
	}

	private void idleLook(boolean start) {
		if (start && random.nextDouble() < 0.03) {
			idleYawGoal = mc.thePlayer.rotationYaw + (float) rand(-30, 30);
			idlePitchGoal = (float) rand(0, 12);
		}
		if (!Float.isNaN(idleYawGoal)) {
			rotateTo(new float[] { idleYawGoal, idlePitchGoal });
		}
	}

	private void faceXZ(double x, double z) {
		double dx = x - mc.thePlayer.posX;
		double dz = z - mc.thePlayer.posZ;
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90F + avoidOffset;
		rotateTo(new float[] { yaw, 6F });
	}

	private void rotateTo(float[] desired) {
		float[] t = smoothRotations(desired, yawSmooth.getInput() / 10, pitchSmooth.getInput() / 10);
		float[] f = fixedRotation(t, new float[] { mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch });
		mc.thePlayer.rotationYaw = f[0];
		mc.thePlayer.rotationPitch = f[1];
	}


	private void wallAvoidance(boolean start) {
		if (!start) {
			return;
		}
		boolean blocked = mc.thePlayer.isCollidedHorizontally && isWalking() && !sprintResetting;
		if (blocked) {
			clearTicks = 0;
			wallTicks++;
			if (wallTicks == wallReaction && mc.thePlayer.onGround) {
				setKey(mc.gameSettings.keyBindJump, true);
				schedule((long) rand(110, 220), () -> setKey(mc.gameSettings.keyBindJump, false));
			}
			if (wallTicks > wallReaction + 12) {
				if (avoidDir == 0) {
					avoidDir = random.nextBoolean() ? 1 : -1;
				}
				float goal = avoidDir * (float) rand(60, 90);
				avoidOffset += (goal - avoidOffset) * 0.12F;
			}
		} else {
			if (wallTicks > 0) {
				wallTicks = 0;
				wallReaction = (int) rand(4, 10);
			}
			clearTicks++;
			if (clearTicks > 10 && avoidOffset != 0F) {
				avoidOffset *= 0.9F;
				if (Math.abs(avoidOffset) < 1F) {
					avoidOffset = 0F;
					avoidDir = 0;
				}
			}
		}
	}

	private void gapping(boolean start) {
		if (phasetick > GAP_TIMEOUT_TICKS) {
			// algo salio mal (item que no se consume, etc.): vuelve a pelear
			releaseUse();
			startWalking();
			gheadtickdelay = GHEAD_DELAY;
			setPhase(Phase.FIGHTING);
			return;
		}
		ItemStack held = mc.thePlayer.getHeldItem();
		if (held != null && isConsumable(held)) {
			if (start) {
				if (mc.gameSettings.keyBindForward.isKeyDown() || mc.gameSettings.keyBindRight.isKeyDown()
						|| mc.gameSettings.keyBindLeft.isKeyDown()) {
					stopWalking();
					return;
				}
				if (!mc.thePlayer.isUsingItem()) {
					if (isGoldenHead(held) || isBakedPotato(held) || isSoup(held)) {
						mc.thePlayer.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(held));
						startWalking();
						setPhase(Phase.FIGHTING);
						gheadtickdelay = GHEAD_DELAY;
					} else {
						mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, held);
					}
				}
			}
		} else {
			startWalking();
			setPhase(Phase.FIGHTING);
		}
	}

	private void panicking(boolean start) {
		// si por lo que sea ya cayo al pit, no hay nada que arreglar
		if (mc.thePlayer.posY < spawny - 3) {
			stopWalking();
			setPhase(Phase.FIGHTING);
			return;
		}
		if (!start) {
			return;
		}

		if (phasetick == 1) {
			stopWalking();
			return;
		}
		if (phasetick <= PANIC_TRIES * PANIC_STEP && phasetick % PANIC_STEP == 0) {
			panicWiggle(phasetick / PANIC_STEP);
			return;
		}
		if (phasetick > PANIC_TRIES * PANIC_STEP + 40) {
			stopWalking();
			if (spawnTries < MAX_SPAWN_TRIES) {
				spawnTries++;
				spawnCommand();
			} else if (quitOnIssue.isToggled()) {
				setToggled(false);
				mc.thePlayer.sendQueue.handleDisconnect(new S40PacketDisconnect(new ChatComponentText("PitBot: quit")));
			} else {
				sessionpause = true;
				currentSession += sessionMinutes.getInputToInt();
				pauseSession(PANIC_WAIT_TICKS);
			}
		}
	}

	/** Intento de salir de un atasco: impares miran al centro, pares giran al azar. */
	private void panicWiggle(int attempt) {
		if (attempt % 2 == 1) {
			float goal = aimRotations(center)[0];
			turnBy(MathHelper.wrapAngleTo180_float(goal - mc.thePlayer.rotationYaw));
		} else {
			turnBy((random.nextBoolean() ? 1 : -1) * (float) rand(90, 180));
		}
		startWalking();
		setKey(mc.gameSettings.keyBindJump, true);
		schedule((long) rand(150, 300), () -> setKey(mc.gameSettings.keyBindJump, false));
	}

	private void pauseSession(int ticks) {
		mc.thePlayer.sendChatMessage("/l");
		waitticks = ticks;
		setPhase(Phase.WAITING);
	}

	private void spawnCommand() {
		waitticks = (int) rand(640, 800);
		setPhase(Phase.WAITING);
		schedule(waitticks - 40, () -> {
			if (PlayerUtil.inGame()) {
				mc.thePlayer.sendChatMessage("/spawn");
			}
		});
	}

	private void setPhase(Phase p) {
		this.phase = p;
		this.phasetick = 0;
		this.cachedNewTarget = null;
		if (p == Phase.WALKING) {
			recoveries = 0;
			recoverTicks = 0;
			stuckCheck = 0;
			if (mc.thePlayer != null) {
				stuckX = mc.thePlayer.posX;
				stuckZ = mc.thePlayer.posZ;
			}
		} else if (p == Phase.FIGHTING) {
			spawnTries = 0;
		}
	}

	/** El patrol se apaga mientras dura un major event. */
	private boolean patrolActive() {
		return patrol.isToggled() && !(majorEvent && waitMajorEvent.isToggled());
	}

	private void setKey(KeyBinding key, boolean down) {
		KeyBinding.setKeyBindState(key.getKeyCode(), down);
	}


	private void releaseUse() {
		setKey(mc.gameSettings.keyBindUseItem, false);
		if (mc.thePlayer != null && mc.thePlayer.isUsingItem()) {
			// envia tambien el RELEASE_USE_ITEM al servidor y limpia el estado del cliente
			mc.playerController.onStoppedUsingItem(mc.thePlayer);
		}
	}

	private void stopWalking() {
		setKey(mc.gameSettings.keyBindForward, false);
		setKey(mc.gameSettings.keyBindRight, false);
		setKey(mc.gameSettings.keyBindLeft, false);
		setKey(mc.gameSettings.keyBindSprint, false);
		setKey(mc.gameSettings.keyBindJump, false);
	}

	private void startWalking() {
		setKey(mc.gameSettings.keyBindForward, true);
		setKey(mc.gameSettings.keyBindSprint, true);
	}

	private boolean isWalking() {
		return mc.gameSettings.keyBindForward.isKeyDown();
	}

	private void say(String message) {
		PlayerUtil.send("\u00a79[PitBot] \u00a77" + message);
	}

	private void takeScreenshot() {
		try {
			ScreenShotHelper.saveScreenshot(mc.mcDataDir, null, Display.getWidth(), Display.getHeight(),
					mc.getFramebuffer());
		} catch (RuntimeException ex) {
			ex.printStackTrace();
		}
	}


	private static final class Task {
		final long due;
		final Runnable action;

		Task(long due, Runnable action) {
			this.due = due;
			this.action = action;
		}
	}

	private void schedule(long delayMs, Runnable action) {
		tasks.add(new Task(System.currentTimeMillis() + Math.max(0L, delayMs), action));
	}

	private void runTasks() {
		if (tasks.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		List<Runnable> ready = new ArrayList<>();
		for (Iterator<Task> it = tasks.iterator(); it.hasNext();) {
			Task t = it.next();
			if (t.due <= now) {
				ready.add(t.action);
				it.remove();
			}
		}
		for (Runnable r : ready) {
			r.run();
		}
	}


	private float health(EntityLivingBase en) {
		return en.getHealth() + en.getAbsorptionAmount();
	}

	private boolean isLowHealth(EntityLivingBase en) {
		return health(en) < lowHealthHearts.getInput() * 2.0D;
	}

	private EntityPlayer getTarget(double range, double attackRange, EntityPlayer skip) {
		List<EntityPlayer> targets = new ArrayList<>(mc.theWorld.playerEntities).stream()
				.filter(en -> en != mc.thePlayer && !FriendUtil.isAFriend(en) && en != skip && !en.isDead && !en.isInvisible()
						&& mc.thePlayer.getDistanceToEntity(en) <= range
						&& (!patrolActive() || distFromHome(en) <= leashDistance.getInput())
						&& en.posY < mc.thePlayer.posY + 8
						&& en.posY > mc.thePlayer.posY - 8
						&& (!visibleOnly.isToggled() || mc.thePlayer.canEntityBeSeen(en)))
				.collect(Collectors.toList());
		targets.sort(Comparator.comparingDouble(en -> mc.thePlayer.getDistanceToEntity(en)));

		List<EntityPlayer> attackTargets = targets.stream()
				.filter(en -> mc.thePlayer.getDistanceToEntity(en) <= attackRange).collect(Collectors.toList());

		if (lowestHealth.isToggled()) {

			List<EntityPlayer> low = attackTargets.stream().filter(this::isLowHealth).collect(Collectors.toList());
			if (!low.isEmpty()) {
				low.sort(Comparator.<EntityPlayer>comparingDouble(en -> health(en))
						.thenComparingDouble(en -> mc.thePlayer.getDistanceToEntity(en)));
				return low.get(0);
			}
		}
		attackTargets.sort(Comparator.comparingDouble(
				en -> Math.abs(angleDifference(targetRotations(en)[0], mc.thePlayer.rotationYaw))));

		if (!attackTargets.isEmpty()) {
			return attackTargets.get(0);
		} else if (!targets.isEmpty()) {
			return targets.get(0);
		}
		return null;
	}

	private void aim(EntityPlayer en, double yawSm, double pitchSm) {
		long now = System.currentTimeMillis();
		if (en != aimTarget) {

			aimTarget = en;
			aimSwitchStart = now;
			aimSwitchLen = Math.max(1L, (long) (switchSmoothMs.getInput() * rand(0.7, 1.3)));
			aimReaction = (long) (switchDelayMs.getInput() * rand(0.55, 1.45));
		}
		long elapsed = now - aimSwitchStart - aimReaction;
		if (elapsed < 0) {
			return;
		}
		double p = Math.min(1.0D, elapsed / (double) aimSwitchLen);

		float[] tr = targetRotations(en);
		tr[0] += avoidOffset;

		if (p >= 1.0D) {
			double attack = attackReach.getInput();
			if (mc.thePlayer.getDistanceToEntity(en) <= attack + 1.5 && !canHit(en, attack + 0.5)) {
				yawSm = Math.max(1.0D, yawSm - 2.5D);
				pitchSm = Math.max(1.0D, pitchSm - 3.5D);
			}
		} else {
			double e = p * p;
			if (yawSm < 9.3D) {
				yawSm = 9.3D + (yawSm - 9.3D) * e;
			}
			if (pitchSm < 9.6D) {
				pitchSm = 9.6D + (pitchSm - 9.6D) * e;
			}
		}

		float[] t = smoothRotations(tr, yawSm / 10, pitchSm / 10);

		float maxYaw = (float) (3.0D + 37.0D * Math.pow(p, 1.5D));
		float maxPitch = maxYaw * 0.6F;
		float dYaw = Math.max(-maxYaw, Math.min(maxYaw, angleDifference(t[0], mc.thePlayer.rotationYaw)));
		float dPitch = Math.max(-maxPitch,
				Math.min(maxPitch, angleDifference(t[1], mc.thePlayer.rotationPitch)));
		t[0] = mc.thePlayer.rotationYaw + dYaw;
		t[1] = mc.thePlayer.rotationPitch + dPitch;

		float[] fixed = fixedRotation(new float[] { t[0], t[1] },
				new float[] { mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch });
		mc.thePlayer.rotationYaw = fixed[0];
		mc.thePlayer.rotationPitch = fixed[1];
	}

	private float[] aimRotations(BlockPos pos) {
		double xDiff = pos.getX() + 0.5 - mc.thePlayer.posX;
		double yDiff = pos.getY() + 0.5 - mc.thePlayer.posY - mc.thePlayer.getEyeHeight();
		double zDiff = pos.getZ() + 0.5 - mc.thePlayer.posZ;
		float yaw = (float) Math.toDegrees(Math.atan2(zDiff, xDiff)) - 90;
		float pitch = (float) -Math.toDegrees(Math.atan2(yDiff, Math.sqrt(xDiff * xDiff + zDiff * zDiff)));
		return new float[] { yaw, pitch };
	}


	private float[] targetRotations(Entity q) {
		AxisAlignedBB bb = q.getEntityBoundingBox();
		double lead = mc.thePlayer.getDistanceToEntity(q) > 2.5F ? 0.5D : 0.0D;
		double vx = Math.max(-0.5D, Math.min(0.5D, q.posX - q.lastTickPosX)) * lead;
		double vz = Math.max(-0.5D, Math.min(0.5D, q.posZ - q.lastTickPosZ)) * lead;
		double x = (bb.minX + bb.maxX) / 2.0D + vx;
		double z = (bb.minZ + bb.maxZ) / 2.0D + vz;
		double eyeY = mc.thePlayer.posY + (double) mc.thePlayer.getEyeHeight();
		double y = Math.max(bb.minY + 0.35D, Math.min(bb.maxY - 0.35D, eyeY - 0.3D));

		double diffX = x - mc.thePlayer.posX;
		double diffY = y - eyeY;
		double diffZ = z - mc.thePlayer.posZ;
		double dist = MathHelper.sqrt_double(diffX * diffX + diffZ * diffZ);
		float yaw = (float) (Math.atan2(diffZ, diffX) * 180.0D / Math.PI) - 90.0F;
		float pitch = (float) (-(Math.atan2(diffY, dist) * 180.0D / Math.PI));
		return new float[] { yaw, pitch };
	}

	private float[] smoothRotations(float[] rotations, double smooth, double smooth2) {
		float yawDiff = angleDifference(rotations[0], mc.thePlayer.rotationYaw);
		float pitchDiff = angleDifference(rotations[1], mc.thePlayer.rotationPitch);

		double yawCalc = (1 - smooth) * (1.0 + 0.1 * Math.abs(yawDiff) / 180.0);
		double pitchCalc = (1 - smooth2) * (1.0 + 0.1 * Math.abs(pitchDiff) / 180.0);

		return new float[] {
				(float) (mc.thePlayer.rotationYaw
						+ MathHelper.wrapAngleTo180_float(rotations[0] - mc.thePlayer.rotationYaw) * yawCalc),
				(float) (mc.thePlayer.rotationPitch
						+ MathHelper.wrapAngleTo180_float(rotations[1] - mc.thePlayer.rotationPitch) * pitchCalc) };
	}

	private float angleDifference(float a, float b) {
		return MathHelper.wrapAngleTo180_float(a - b);
	}

	private float[] fixedRotation(float[] rotations, float[] last) {
		float f = mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
		float gcd = f * f * f * 1.2F;

		float deltaYaw = rotations[0] - last[0];
		float deltaPitch = rotations[1] - last[1];

		return new float[] { last[0] + (deltaYaw - (deltaYaw % gcd)), last[1] + (deltaPitch - (deltaPitch % gcd)) };
	}


	private boolean isConsumable(ItemStack s) {
		return isGoldenApple(s) || isGoldenHead(s) || isSoup(s) || isBakedPotato(s) || isOlympusPotion(s);
	}

	private boolean isGoldenApple(ItemStack s) {
		return s.getItem() == Items.golden_apple;
	}

	private boolean isGoldenHead(ItemStack s) {
		return s.getItem() == Items.skull;
	}

	private boolean isBakedPotato(ItemStack s) {
		return s.getItem() == Items.baked_potato;
	}

	private boolean isOlympusPotion(ItemStack s) {
		return s.getItem() == Items.potionitem;
	}

	private boolean isSoup(ItemStack s) {
		return s.getItem() == Items.mushroom_stew;
	}

	private boolean hasDiamondChestplate(EntityPlayer player) {
		for (ItemStack stack : player.inventory.armorInventory) {
			if (stack != null && stack.getItem() instanceof ItemArmor) {
				ItemArmor armor = (ItemArmor) stack.getItem();
				if (armor.getArmorMaterial() == ItemArmor.ArmorMaterial.DIAMOND && armor.armorType == 1) {
					return true;
				}
			}
		}
		return false;
	}


	private double rand(double min, double max) {
		return min + (max - min) * random.nextDouble();
	}

	private static int minutes(int seconds) {
		return seconds / 60;
	}

	private static String formatTime(int seconds) {
		int rem = seconds % 60;
		return minutes(seconds) + (rem < 10 ? ":0" + rem : ":" + rem);
	}


	private static final class PitBotScreen extends GuiScreen {
		private final PitBot module;

		PitBotScreen(PitBot module) {
			this.module = module;
		}

		@Override
		protected void keyTyped(char typedChar, int keyCode) {
			if (keyCode == Keyboard.KEY_ESCAPE || (module.getKey() != 0 && keyCode == module.getKey())) {
				module.setToggled(false);
			}
		}

		@Override
		public boolean doesGuiPauseGame() {
			return false;
		}
	}
}
