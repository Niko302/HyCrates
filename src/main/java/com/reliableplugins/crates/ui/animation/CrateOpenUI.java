package com.reliableplugins.crates.ui.animation;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.config.CrateConfig;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateItem;
import com.reliableplugins.crates.util.TinyMsg;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class CrateOpenUI
        extends InteractiveCustomUIPage<CrateOpenUI.Data> {

    private static final String PAGE_LAYOUT = "Pages/ReliableCrates/CrateOpenPage.ui";

    private static final String KEY_ACTION = "Action";
    private static final String ACTION_CLOSE = "Close";

    private final PlayerRef playerRef;
    private final Player player;
    private final ReliableCratesPlugin plugin;
    private final Crate crate;

    private final List<CrateItem> strip = new ArrayList<>();

    private volatile boolean rolling = false;

    private CrateItem predeterminedWinner;
    private int stripIndex = 0;

    private final Object rollLock = new Object();
    private ScheduledFuture<?> rollTask;

    private int tickCounter = 0;
    private int stopAt = 0;
    private int step = 0;

    // =========================
    // CODEC
    // =========================
    public static final BuilderCodec<Data> CODEC =
            BuilderCodec.builder(Data.class, Data::new)
                    .addField(new KeyedCodec<>(KEY_ACTION, Codec.STRING),
                            (d, v) -> d.action = v,
                            d -> d.action)
                    .build();

    public CrateOpenUI(PlayerRef playerRef,
                       Player player,
                       ReliableCratesPlugin plugin,
                       Crate crate) {

        super(playerRef, CustomPageLifetime.CanDismiss, CODEC);
        this.playerRef = playerRef;
        this.player = player;
        this.plugin = plugin;
        this.crate = crate;
    }

    private CrateConfig.Animation anim() {
        return plugin.getCrateConfig().getAnimation();
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref,
                      @Nonnull UICommandBuilder commands,
                      @Nonnull UIEventBuilder events,
                      @Nonnull Store<EntityStore> store) {

        stopRollTask();
        rolling = false;

        commands.append(PAGE_LAYOUT);
        commands.set(
                "#PageTitle.Text",
                plugin.getCrateConfig()
                        .getCratesText()
                        .openingCrateTitle
                        .replace("{crate}", crate.getCrateTitle())
        );

        if (crate.getItems().isEmpty()) {
            commands.set("#ResultLabel.Text", "Crate has no items!");
            return;
        }

        if (predeterminedWinner == null) {
            predeterminedWinner = crate.rollRandomItem(player);
        }

        if (strip.isEmpty()) {
            generateStrip(player);
        }

        renderWindow(commands);
        commands.set("#ResultLabel.Text", "");

        // ===== CLOSE BUTTON =====
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#CloseButton",
                EventData.of(KEY_ACTION, ACTION_CLOSE),
                false
        );

        startRoll();
    }

    // =========================
    // STRIP LOGIC
    // =========================

    private void generateStrip(Player player) {

        strip.clear();

        int centerOffset = Math.max(0, anim().centerOffset);

        int stopAt = Math.max(1, anim().itemShifts);

        int winnerIndex = stopAt + centerOffset;

        int size = winnerIndex + 20; // buffer after winner so reel keeps spinning

        for (int i = 0; i < size; i++) {

            if (i == winnerIndex) {
                strip.add(predeterminedWinner);
                continue;
            }

            CrateItem item = crate.rollRandomItem(player);
            if (item != null) {
                strip.add(item);
            }
        }

        stripIndex = 0;
    }

    private void renderWindow(UICommandBuilder commands) {
        setIcon(commands, "#Icon0", getStripAt(stripIndex));
        setIcon(commands, "#Icon1", getStripAt(stripIndex + 1));
        setIcon(commands, "#Icon2", getStripAt(stripIndex + 2));
        setIcon(commands, "#Icon3", getStripAt(stripIndex + 3));
        setIcon(commands, "#Icon4", getStripAt(stripIndex + 4));
        setIcon(commands, "#Icon5", getStripAt(stripIndex + 5));
        setIcon(commands, "#Icon6", getStripAt(stripIndex + 6));
    }

    private void setIcon(UICommandBuilder commands, String selector, CrateItem item) {
        String nameSelector = selector + "Name";
        commands.set(nameSelector + ".Text", "");

        if (item == null || item.getItemId() == null || item.getItemId().isEmpty()) {
            commands.set(selector + ".ItemId", "");
            return;
        }

        commands.set(selector + ".ItemId", item.getItemId());

        CrateConfig.Animation cfg = anim();
        if (!cfg.showRewardNames) return;
        if (cfg.showNameOnlyOnWinner && !"#Icon3".equals(selector)) return;

        if (item.getName() != null && !item.getName().isBlank()) {
            commands.set(nameSelector + ".Text", item.getName());
        }
    }

    private CrateItem getStripAt(int index) {
        if (strip.isEmpty()) return null;
        int safe = index % strip.size();
        if (safe < 0) safe += strip.size();
        return strip.get(safe);
    }

    // =========================
    // ROLLING
    // =========================

    private void startRoll() {
        synchronized (rollLock) {
            if (rolling) return;

            rolling = true;
            stopRollTask();

            tickCounter = 0;
            step = 0;
            stripIndex = 0;
            stopAt = Math.max(1, anim().itemShifts);

            scheduleNextTick(0);
        }
    }

    private void scheduleNextTick(long delayMs) {
        rollTask = HytaleServer.SCHEDULED_EXECUTOR
                .schedule(this::tickRoll, delayMs, TimeUnit.MILLISECONDS);
    }

    private void tickRoll() {
        synchronized (rollLock) {
            if (!rolling) return;

            tickCounter++;
            int delaySteps = calculateDelaySteps(step, stopAt);

            if (tickCounter % delaySteps == 0) {
                stripIndex++;

                UICommandBuilder update = new UICommandBuilder();
                renderWindow(update);
                update.set("#ResultLabel.Text", "");
                sendUpdate(update, false);

                if (step % Math.max(1, anim().rollSoundEvery) == 0) {
                    playSoundToPlayer(anim().rollSound);
                }

                step++;
            }

            if (step >= stopAt) {
                finishRoll();
                return;
            }

            scheduleNextTick(Math.max(1, anim().schedulerTickMs));
        }
    }

    private int calculateDelaySteps(int step, int stopAt) {
        double progress = stopAt <= 0 ? 1.0 : (step / (double) stopAt);

        int result = 1;
        for (CrateConfig.DelayStage stage : anim().waitTickPerProgress) {
            if (stage != null && progress >= stage.progress) {
                result = Math.max(1, stage.waitTicks);
            }
        }
        return result;
    }

    private void finishRoll() {
        CrateItem winner = predeterminedWinner;

        UICommandBuilder done = new UICommandBuilder();
        renderWindow(done);

        if (winner != null) {
            done.set("#ResultLabel.Text", "You won: " + winner.getName());
            sendUpdate(done, false);

            sendRewardMessage(winner);
            crate.giveReward(player, winner);
            playSoundToPlayer(anim().winSound);
        } else {
            done.set("#ResultLabel.Text", "No winner?");
            sendUpdate(done, false);
        }

        rolling = false;
        stopRollTask();
    }

    // =========================
    // CLOSE HANDLING
    // =========================

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref,
                                @Nonnull Store<EntityStore> store,
                                @Nonnull Data data) {

        if (data == null || data.action == null) return;

        if (ACTION_CLOSE.equalsIgnoreCase(data.action)) {
            this.close(); // ✅ EXPLICIT CLOSE
        }
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref,
                          @Nonnull Store<EntityStore> store) {

        super.onDismiss(ref, store);

        synchronized (rollLock) {
            if (!rolling) {
                stopRollTask();
                return;
            }

            rolling = false;
            stopRollTask();

            CrateItem winner = predeterminedWinner;

            if (winner != null) {
                sendRewardMessage(winner);
//                player.sendMessage(
//                        Message.raw("You closed early! You won: " + winner.getName())
//                );
                NotificationUtil.sendNotification(
                        player.getPlayerRef().getPacketHandler(),
                        Message.raw("You closed early! You won: " + winner.getName())
                );
                crate.giveReward(player, winner);
            } else {
//                player.sendMessage(
//                        Message.raw("You closed early, but no winner was found.")
//                );
                NotificationUtil.sendNotification(
                        player.getPlayerRef().getPacketHandler(),
                        Message.raw("You closed early, but no winner was found.")
                );

            }
        }
    }

    private void playSoundToPlayer(String soundId) {
        if (soundId == null || soundId.isBlank()) return;

        int idx = SoundEvent.getAssetMap().getIndex(soundId);
        if (idx <= 0) return;

        World world = player.getWorld();
        world.execute(() ->
                SoundUtil.playSoundEvent2dToPlayer(
                        player.getPlayerRef(), idx, SoundCategory.SFX
                )
        );
    }

    private void stopRollTask() {
        if (rollTask != null) {
            rollTask.cancel(false);
            rollTask = null;
        }
    }

    private void sendRewardMessage(CrateItem winner) {
        String msg = plugin.getCrateConfig().getMessages().winningItem;
        if (msg != null && !msg.isBlank()) {
            String playerName = player.getPlayerRef().getUsername().toLowerCase();
            playerRef.sendMessage(TinyMsg.parse(
                    msg.replace("{player}", playerName)
                            .replace("{item}", winner.getName())
                            .replace("{amount}", String.valueOf(winner.getAmount()))
                            .replace("{crate}", crate.getName())
            ));
        }
    }

    // =========================
    // DATA
    // =========================
    public static class Data {
        public String action;
    }
}
