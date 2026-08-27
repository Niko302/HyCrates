package com.reliableplugins.crates.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateItem;
import com.reliableplugins.crates.model.PlayerKeyData;
import com.reliableplugins.crates.ui.animation.CrateOpenUI;
import com.reliableplugins.crates.util.TinyMsg;

import javax.annotation.Nonnull;
import java.util.List;

public class CratePreviewUI extends InteractiveCustomUIPage<CratePreviewUI.PreviewData> {

    private static final String PAGE_LAYOUT = "Pages/ReliableCrates/CratePreviewPage.ui";
    private static final String ENTRY_LAYOUT = "Pages/ReliableCrates/CratePreviewItemEntry.ui";

    private static final String KEY_ACTION = "Action";

    private static final String ACTION_OPEN = "Open";
    private static final String ACTION_CLOSE = "Close";

    private final PlayerRef playerRef;
    private final Player player;
    private final ReliableCratesPlugin plugin;
    private final Crate crate;

    public static final BuilderCodec<PreviewData> CODEC =
            BuilderCodec.builder(PreviewData.class, PreviewData::new)
                    .addField(new KeyedCodec<>(KEY_ACTION, Codec.STRING),
                            (d, v) -> d.action = v,
                            d -> d.action)
                    .build();

    public CratePreviewUI(PlayerRef playerRef, Player player, ReliableCratesPlugin plugin, Crate crate) {
        super(playerRef, CustomPageLifetime.CanDismiss, CODEC);
        this.playerRef = playerRef;
        this.player = player;
        this.plugin = plugin;
        this.crate = crate;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref,
                      @Nonnull UICommandBuilder commands,
                      @Nonnull UIEventBuilder events,
                      @Nonnull Store<EntityStore> store) {

        commands.append(PAGE_LAYOUT);

        commands.set("#PageTitle.Text", plugin.getCrateConfig().getCratesText().cratePreviewTitle.replace("{crate}", crate.getCrateTitle()));

        // show crate name/title
        commands.set("#CrateNameLabel.Text", crate.getCrateTitle());

        // optional static label (no async updates = no crashes)
        commands.set("#KeyCountLabel.Text", "Key count: ...");

        store.getExternalData().getWorld().execute(() -> {
            try {
                String labelText;
                if (crate.getPhysicalKeyId().isPresent() && !crate.getPhysicalKeyId().get().isEmpty()) {
                    ItemStack keyItem = new ItemStack(crate.getPhysicalKeyId().get());
                    int itemCount = player.getInventory()
                            .getCombinedHotbarFirst()
                            .countItemStacks(stack ->
                                    stack != null && stack.getItemId().equals(keyItem.getItemId())
                            );
                    int required = crate.getPhysicalKeyCount().orElse(1);
                    labelText = plugin.getCrateConfig().getCratesText().physicalKeyCountLabel
                            .replace("{count}", String.valueOf(itemCount))
                            .replace("{required}", String.valueOf(required));
                } else {
                    PlayerKeyData keyData = store.ensureAndGetComponent(
                            ref,
                            plugin.getCrateManager().getPlayerKeyDataComponent()
                    );
                    int keys = keyData.getKeys(crate.getName());
                    labelText = plugin.getCrateConfig().getCratesText().virtualKeyCountLabel
                            .replace("{count}", String.valueOf(keys));
                }

                UICommandBuilder update = new UICommandBuilder();
                update.set("#KeyCountLabel.Text", labelText);

                sendUpdate(update, false);

            } catch (Throwable t) {
                UICommandBuilder update = new UICommandBuilder();
                update.set("#KeyCountLabel.Text", plugin.getCrateConfig().getCratesText().virtualKeyCountLabel
                        .replace("{count}", "?"));

                sendUpdate(update, false);
            }
        });

        // build item preview grid
        buildGrid(commands, crate.getItems());

        // Set button texts using config
        commands.set("#OpenButtonLabel.Text", plugin.getCrateConfig().getCratesText().openButtonText);
        commands.set("#CloseButtonLabel.Text", plugin.getCrateConfig().getCratesText().closeButtonText);

        // open
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#OpenButton",
                EventData.of(KEY_ACTION, ACTION_OPEN),
                false
        );

        // close
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#CloseButton",
                EventData.of(KEY_ACTION, ACTION_CLOSE),
                false
        );
    }

    private void buildGrid(UICommandBuilder commands, List<CrateItem> items) {
        commands.clear("#ItemGrid");

        final int ITEMS_PER_ROW = 7;
        final int MAX_ITEMS = 50;

        int rowIndex = -1;
        int max = Math.min(items.size(), MAX_ITEMS);

        for (int i = 0; i < max; i++) {
            int col = i % ITEMS_PER_ROW;

            if (col == 0) {
                rowIndex++;
                commands.appendInline(
                        "#ItemGrid",
                        "Group { LayoutMode: Left; Anchor: (Height: 125); Padding: (Bottom: 12); }"
                );
            }

            commands.append("#ItemGrid[" + rowIndex + "]", ENTRY_LAYOUT);

            String selector = "#ItemGrid[" + rowIndex + "][" + col + "]";
            CrateItem item = items.get(i);

            commands.set(selector + ".Anchor.Left", col == 0 ? 0 : 8);
            commands.set(selector + " #Icon.ItemId", item.getItemId());

            commands.set(selector + ".TooltipTextSpans", plugin.getCrateConfig().formatItemTooltip(crate, item));

        }
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref,
                                @Nonnull Store<EntityStore> store,
                                @Nonnull PreviewData data) {
        super.handleDataEvent(ref, store, data);

        if (data == null || data.action == null) return;

        if (ACTION_OPEN.equalsIgnoreCase(data.action)) {

            store.getExternalData().getWorld().execute(() -> {
                try {
                    boolean hasKey = false;
                    if (crate.getPhysicalKeyId().isPresent() && !crate.getPhysicalKeyId().get().isEmpty()) {
                        int required = crate.getPhysicalKeyCount().orElse(1);
                        int itemCount = player.getInventory()
                                .getCombinedHotbarFirst()
                                .countItemStacks(stack ->
                                        stack != null && stack.getItemId().equals(crate.getPhysicalKeyId().get())
                                );
                        if (itemCount >= required) {
                            ItemStackTransaction tx = player.getInventory()
                                    .getCombinedHotbarFirst()
                                    .removeItemStack(new ItemStack(crate.getPhysicalKeyId().get(), required));
                            if (tx.succeeded()) {
                                hasKey = true;
                            }
                        }
                    } else {
                        PlayerKeyData keyData = store.ensureAndGetComponent(
                                ref,
                                plugin.getCrateManager().getPlayerKeyDataComponent()
                        );
                        int keys = keyData.getKeys(crate.getName());
                        if (keys > 0) {
                            keyData.takeKeys(crate.getName(), 1);
                            plugin.getCrateManager().updateKeyCount(playerRef.getUuid(), crate.getName(), keys);
                            hasKey = true;
                        }
                    }

                    if (!hasKey) {
//                        player.sendMessage(
//                                TinyMsg.parse(plugin.getCrateConfig().getMessages().notEnoughKeys)
//                        );
                        NotificationUtil.sendNotification(
                                player.getPlayerRef().getPacketHandler(),
                                TinyMsg.parse(plugin.getCrateConfig().getMessages().notEnoughKeys)
                        );
                        return;
                    }

                    if (isInventoryFull(ref, store)) {
//                        player.sendMessage(
//                                TinyMsg.parse(plugin.getCrateConfig().getMessages().inventoryFull)
//                        );
                        NotificationUtil.sendNotification(
                                player.getPlayerRef().getPacketHandler(),
                                TinyMsg.parse(plugin.getCrateConfig().getMessages().inventoryFull)
                        );
                        close();
                        return;
                    }

                    boolean doAnimation = plugin.getCrateConfig().getAnimation().enabled;

                    if (doAnimation) {

                        player.getPageManager().openCustomPage(
                                ref,
                                store,
                                new CrateOpenUI(playerRef, player, plugin, crate)
                        );
                    } else {
                        CrateItem rewardedItem = crate.rollRandomItem(player);
                        if (rewardedItem != null) {

                            crate.giveReward(player, rewardedItem);

                            // Update the key count label after opening
                            String labelText;
                            if (crate.getPhysicalKeyId().isPresent() && !crate.getPhysicalKeyId().get().isEmpty()) {
                                int itemCount = player.getInventory()
                                        .getCombinedHotbarFirst()
                                        .countItemStacks(stack ->
                                                stack != null && stack.getItemId().equals(crate.getPhysicalKeyId().get())
                                        );
                                int required = crate.getPhysicalKeyCount().orElse(1);
                                labelText = plugin.getCrateConfig().getCratesText().physicalKeyCountLabel
                                        .replace("{count}", String.valueOf(itemCount))
                                        .replace("{required}", String.valueOf(required));
                            } else {
                                PlayerKeyData keyData = store.ensureAndGetComponent(
                                        ref,
                                        plugin.getCrateManager().getPlayerKeyDataComponent()
                                );
                                int remainingKeys = keyData.getKeys(crate.getName());
                                labelText = plugin.getCrateConfig().getCratesText().virtualKeyCountLabel
                                        .replace("{count}", String.valueOf(remainingKeys));
                            }

                            UICommandBuilder update = new UICommandBuilder();
                            update.set("#KeyCountLabel.Text", labelText);

                            sendUpdate(update, false);

                        } else {
//                            player.sendMessage(Message.raw("Crate has no items to reward."));
                            NotificationUtil.sendNotification(
                                    player.getPlayerRef().getPacketHandler(),
                                    Message.raw("Crate has no items to reward.")
                            );
                        }
                    }

                } catch (Throwable t) {
                    t.printStackTrace();
//                    player.sendMessage(Message.raw("Failed to open crate."));
                    NotificationUtil.sendNotification(
                            player.getPlayerRef().getPacketHandler(),
                            Message.raw("Failed to open crate.")
                    );
                }
            });

            return;
        }

        if (ACTION_CLOSE.equalsIgnoreCase(data.action)) {
//            player.sendMessage(Message.raw("Closed crate preview."));
            this.close();
        }
    }

    private boolean isInventoryFull(Ref<EntityStore> ref, Store<EntityStore> store) {
        var container = InventoryComponent.getCombined(
                store,
                ref,
                InventoryComponent.HOTBAR_FIRST
        );

        if (container == null) {
            return true;
        }

        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack stack = container.getItemStack(slot);

            if (ItemStack.isEmpty(stack)) {
                return false;
            }
        }

        return true;
    }

    public static class PreviewData {
        public String action;
    }
}
