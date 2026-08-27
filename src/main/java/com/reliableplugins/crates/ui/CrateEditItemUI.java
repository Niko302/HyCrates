package com.reliableplugins.crates.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.reliableplugins.crates.ReliableCratesPlugin;
import com.reliableplugins.crates.model.Crate;
import com.reliableplugins.crates.model.CrateItem;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CrateEditItemUI extends InteractiveCustomUIPage<CrateEditItemUI.EventDataPayload> {

    private static final String PAGE_LAYOUT = "Pages/ReliableCrates/CrateEditItemPage.ui";
    private static final String COMMAND_ROW_LAYOUT = "Pages/ReliableCrates/CrateEditCommandRow.ui";

    // ===== KEYS =====
    private static final String KEY_ACTION = "Action";
    private static final String KEY_INDEX = "Index";

    private static final String KEY_ITEM_ID = "@ItemId";
    private static final String KEY_REWARD_NAME = "@RewardName";
    private static final String KEY_AMOUNT = "@Amount";
    private static final String KEY_CHANCE = "@Chance";
    private static final String KEY_COMMAND = "@Command";

    private static final String KEY_ITEM_ID_SEARCH = "@ItemIdSearch";
    private static final String KEY_ITEM_ID_SELECTED = "@ItemIdSelected";

    // ===== ACTIONS =====
    private static final String ACTION_ADD_COMMAND = "AddCommand";
    private static final String ACTION_DELETE_COMMAND = "DeleteCommand";

    private static final String ACTION_UPDATE_ITEM_ID = "UpdateItemId";
    private static final String ACTION_UPDATE_REWARD_NAME = "UpdateRewardName";

    private static final String ACTION_DELETE_ITEM = "DeleteItem";

    private static final String ACTION_SAVE = "Save";
    private static final String ACTION_BACK = "Back";

    private final PlayerRef playerRef;
    private final Player player;
    private final ReliableCratesPlugin plugin;

    private final CrateEditUI backPage;
    private final Crate crate;
    private final int itemIndex;

    // cached form fields
    private String cachedItemId;
    private String cachedRewardName;
    private int cachedAmount;
    private int cachedChance; // stored as chance*10 (example: 15.0% = 150)

    private String cachedCommandInput = "";
    private final List<String> commands = new ArrayList<>();

    private String cachedItemIdSearch = "";
    private String cachedSelectedItemId = "";

    public static final BuilderCodec<EventDataPayload> CODEC =
            BuilderCodec.builder(EventDataPayload.class, EventDataPayload::new)
                    .addField(new KeyedCodec<>(KEY_ACTION, Codec.STRING),
                            (d, v) -> d.action = v, d -> d.action)
                    .addField(new KeyedCodec<>(KEY_INDEX, Codec.STRING),
                            (d, v) -> d.index = v, d -> d.index)
                    .addField(new KeyedCodec<>(KEY_ITEM_ID, Codec.STRING),
                            (d, v) -> d.itemId = v, d -> d.itemId)
                    .addField(new KeyedCodec<>(KEY_REWARD_NAME, Codec.STRING),
                            (d, v) -> d.rewardName = v, d -> d.rewardName)
                    .addField(new KeyedCodec<>(KEY_AMOUNT, Codec.INTEGER),
                            (d, v) -> d.amount = v, d -> d.amount)
                    .addField(new KeyedCodec<>(KEY_CHANCE, Codec.INTEGER),
                            (d, v) -> d.chance = v, d -> d.chance)
                    .addField(new KeyedCodec<>(KEY_COMMAND, Codec.STRING),
                            (d, v) -> d.command = v, d -> d.command)

                    .addField(new KeyedCodec<>(KEY_ITEM_ID_SEARCH, Codec.STRING),
                            (d, v) -> d.itemIdSearch = v, d -> d.itemIdSearch)
                    .addField(new KeyedCodec<>(KEY_ITEM_ID_SELECTED, Codec.STRING),
                            (d, v) -> d.itemIdSelected = v, d -> d.itemIdSelected)

                    .build();

    public CrateEditItemUI(PlayerRef playerRef,
                           Player player,
                           ReliableCratesPlugin plugin,
                           CrateEditUI backPage,
                           Crate crate,
                           int itemIndex) {

        super(playerRef, CustomPageLifetime.CanDismiss, CODEC);

        this.playerRef = playerRef;
        this.player = player;
        this.plugin = plugin;
        this.backPage = backPage;

        this.crate = crate;
        this.itemIndex = itemIndex;

        CrateItem item = crate.getItems().get(itemIndex);

        this.cachedItemId = item.getItemId() != null ? item.getItemId() : "";
        this.cachedRewardName = item.getName() != null ? item.getName() : "";
        this.cachedAmount = item.getAmount();

        // convert float chance -> times10 int
        this.cachedChance = (int) (item.getChance() * 10.0f);

        // dropdown start state
        this.cachedSelectedItemId = this.cachedItemId;
        this.cachedItemIdSearch = "";

        this.commands.clear();
        if (item.getCommands() != null) {
            this.commands.addAll(item.getCommands());
        }
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref,
                      @Nonnull UICommandBuilder commandsBuilder,
                      @Nonnull UIEventBuilder events,
                      @Nonnull Store<EntityStore> store) {

        commandsBuilder.append(PAGE_LAYOUT);

        // ===== ItemId dropdown/search build =====
        commandsBuilder.set("#ItemIdSearchInput.Value", cachedItemIdSearch);
        buildItemIdDropdown(commandsBuilder);

        // reward name initial
        commandsBuilder.set("#RewardNameInput.Value", cachedRewardName);

        // ===== AMOUNT SLIDER =====
        commandsBuilder.set("#AmountSlider.Min", 1);
        commandsBuilder.set("#AmountSlider.Max", 100);
        commandsBuilder.set("#AmountSlider.Step", 1);
        commandsBuilder.set("#AmountSlider.Value", cachedAmount);
        commandsBuilder.set("#AmountValueLabel.Text", String.valueOf(cachedAmount));

        // ===== CHANCE SLIDER (0 - 1000) => 0.0% - 100.0% =====
        commandsBuilder.set("#ChanceSlider.Min", 0);
        commandsBuilder.set("#ChanceSlider.Max", 1000);
        commandsBuilder.set("#ChanceSlider.Step", 1);
        commandsBuilder.set("#ChanceSlider.Value", cachedChance);
        commandsBuilder.set("#ChanceValueLabel.Text", formatChance(cachedChance));

        // icon preview
        if (cachedItemId != null && !cachedItemId.isEmpty()) {
            commandsBuilder.set("#ItemPreviewIcon.ItemId", cachedItemId);
        }

        // cached command input
        commandsBuilder.set("#CommandInput.Value", cachedCommandInput);

        // rebuild commands
        rebuildCommandList(commandsBuilder, events);

        // ===== ITEM ID SEARCH EVENTS =====
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemIdSearchInput",
                EventData.of(KEY_ITEM_ID_SEARCH, "#ItemIdSearchInput.Value"),
                false
        );

        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ItemIdDropdown",
                EventData.of(KEY_ITEM_ID_SELECTED, "#ItemIdDropdown.Value"),
                false
        );

        // ===== OTHER TYPING EVENTS =====
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#RewardNameInput",
                EventData.of(KEY_REWARD_NAME, "#RewardNameInput.Value"), false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#CommandInput",
                EventData.of(KEY_COMMAND, "#CommandInput.Value"), false);

        // ===== SLIDER EVENTS =====
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#AmountSlider",
                EventData.of(KEY_AMOUNT, "#AmountSlider.Value"), false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ChanceSlider",
                EventData.of(KEY_CHANCE, "#ChanceSlider.Value"), false);

        // ===== UPDATE BUTTONS =====
        events.addEventBinding(CustomUIEventBindingType.Activating, "#UpdateItemIdButton",
                EventData.of(KEY_ACTION, ACTION_UPDATE_ITEM_ID)
                        .append(KEY_ITEM_ID, "#ItemIdDropdown.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.Activating, "#UpdateRewardNameButton",
                EventData.of(KEY_ACTION, ACTION_UPDATE_REWARD_NAME)
                        .append(KEY_REWARD_NAME, "#RewardNameInput.Value"),
                false);

        // ===== DELETE BUTTON =====
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#DeleteItemButton",
                EventData.of(KEY_ACTION, ACTION_DELETE_ITEM),
                false
        );

        // ===== ADD COMMAND =====
        events.addEventBinding(CustomUIEventBindingType.Activating, "#AddCommandButton",
                EventData.of(KEY_ACTION, ACTION_ADD_COMMAND)
                        .append(KEY_COMMAND, "#CommandInput.Value"),
                false);

        // ===== SAVE / BACK =====
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SaveButton",
                EventData.of(KEY_ACTION, ACTION_SAVE), false);

        events.addEventBinding(CustomUIEventBindingType.Activating, "#BackButton",
                EventData.of(KEY_ACTION, ACTION_BACK), false);
    }

    private void buildItemIdDropdown(UICommandBuilder commandsBuilder) {

        List<String> allItemIds = getAllItemIds();

        String query = cachedItemIdSearch == null ? "" : cachedItemIdSearch.trim().toLowerCase(Locale.ENGLISH);

        List<String> filtered = new ArrayList<>();
        for (String id : allItemIds) {
            if (id == null) continue;

            String lower = id.toLowerCase(Locale.ENGLISH);
            if (query.isEmpty() || lower.contains(query)) {
                filtered.add(id);
            }
        }

        filtered.sort(String.CASE_INSENSITIVE_ORDER);

        if (filtered.isEmpty()) {
            commandsBuilder.set("#ItemIdDropdown.Entries",
                    List.of(new DropdownEntryInfo(LocalizableString.fromString("(No results)"), ""))
            );
            cachedSelectedItemId = "";
            commandsBuilder.set("#ItemIdDropdown.Value", "");
            return;
        }

        if (cachedSelectedItemId == null || cachedSelectedItemId.trim().isEmpty()
                || !containsIgnoreCase(filtered, cachedSelectedItemId)) {
            cachedSelectedItemId = filtered.get(0);
        }

        List<DropdownEntryInfo> entries = new ArrayList<>(filtered.size());
        for (String id : filtered) {
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(id), id));
        }

        // just in case: stable sort for UI
        entries.sort(Comparator.comparing(e -> e.toString().toLowerCase(Locale.ENGLISH)));

        commandsBuilder.set("#ItemIdDropdown.Entries", entries);
        commandsBuilder.set("#ItemIdDropdown.Value", cachedSelectedItemId);
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s != null && s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private List<String> getAllItemIds() {
        Map<String, Item> itemsMap = ReliableCratesPlugin.ITEMS;

        if (itemsMap == null || itemsMap.isEmpty()) {
            return new ArrayList<>();
        }

        return new ArrayList<>(itemsMap.keySet());
    }

    private static String formatChance(int chanceTimes10) {
        double chance = chanceTimes10 / 10.0;
        return String.format(Locale.ENGLISH, "%.1f%%", chance);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref,
                                @Nonnull Store<EntityStore> store,
                                @Nonnull EventDataPayload data) {

        super.handleDataEvent(ref, store, data);
        if (data == null) return;

        boolean itemSearchChanged = false;

        if (data.itemIdSearch != null) {
            cachedItemIdSearch = data.itemIdSearch;
            itemSearchChanged = true;
        }

        if (data.itemIdSelected != null) {
            cachedSelectedItemId = data.itemIdSelected;
            cachedItemId = cachedSelectedItemId;
        }

        if (itemSearchChanged) {
            UICommandBuilder update = new UICommandBuilder();
            UIEventBuilder updateEvents = new UIEventBuilder();

            buildItemIdDropdown(update);

            sendUpdate(update, updateEvents, false);
            return;
        }

        // cache typing
        if (data.rewardName != null) cachedRewardName = data.rewardName;
        if (data.command != null) cachedCommandInput = data.command;

        // live slider updates
        if (data.amount != null) {
            cachedAmount = clamp(data.amount, 1, 100);

            UICommandBuilder update = new UICommandBuilder();
            update.set("#AmountValueLabel.Text", String.valueOf(cachedAmount));
            update.set("#AmountSlider.Value", cachedAmount);
            sendUpdate(update, false);
        }

        if (data.chance != null) {
            cachedChance = clamp(data.chance, 0, 1000);

            UICommandBuilder update = new UICommandBuilder();
            update.set("#ChanceValueLabel.Text", formatChance(cachedChance));
            update.set("#ChanceSlider.Value", cachedChance);
            sendUpdate(update, false);
        }

        if (data.action == null) return;

        // preview update
        if (ACTION_UPDATE_ITEM_ID.equalsIgnoreCase(data.action)) {
            UICommandBuilder update = new UICommandBuilder();

            if (cachedItemId != null && !cachedItemId.isEmpty()) {
                update.set("#ItemPreviewIcon.ItemId", cachedItemId);
            }

            sendUpdate(update, false);
            return;
        }

        // delete item
        if (ACTION_DELETE_ITEM.equalsIgnoreCase(data.action)) {
            List<CrateItem> items = crate.getItems();
            if (items == null || itemIndex < 0 || itemIndex >= items.size()) return;

            CrateItem removed = items.remove(itemIndex);

            plugin.getCrateManager().saveCrates();

//            player.sendMessage(Message.raw("Deleted crate item: " +
//                    (removed.getName() != null ? removed.getName() : removed.getItemId())));

            NotificationUtil.sendNotification(
                    player.getPlayerRef().getPacketHandler(),
                    Message.raw("Deleted crate item: " +
                            (removed.getName() != null ? removed.getName() : removed.getItemId()))
            );

            if (backPage != null) {
                player.getPageManager().openCustomPage(ref, store, backPage);
            }
            return;
        }

        if (ACTION_UPDATE_REWARD_NAME.equalsIgnoreCase(data.action)) {
//            player.sendMessage(Message.raw("Updated reward name -> " + cachedRewardName));
            NotificationUtil.sendNotification(
                    player.getPlayerRef().getPacketHandler(),
                    Message.raw("Updated reward name -> " + cachedRewardName)
            );

            return;
        }

        // add command
        if (ACTION_ADD_COMMAND.equalsIgnoreCase(data.action)) {
            String cmd = cachedCommandInput != null ? cachedCommandInput.trim() : "";
            if (cmd.isEmpty()) {
//                player.sendMessage(Message.raw("Type a command first."));
                NotificationUtil.sendNotification(
                        player.getPlayerRef().getPacketHandler(),
                        Message.raw("Type a command first.")
                );
                return;
            }

            commands.add(cmd);
            cachedCommandInput = "";

            UICommandBuilder update = new UICommandBuilder();
            UIEventBuilder updateEvents = new UIEventBuilder();

            update.set("#CommandInput.Value", "");
            rebuildCommandList(update, updateEvents);

            sendUpdate(update, updateEvents, false);
            return;
        }

        // delete command
        if (ACTION_DELETE_COMMAND.equalsIgnoreCase(data.action)) {
            if (data.index == null) return;

            int idx;
            try {
                idx = Integer.parseInt(data.index);
            } catch (NumberFormatException ignored) {
                return;
            }

            if (idx < 0 || idx >= commands.size()) return;

            commands.remove(idx);

            UICommandBuilder update = new UICommandBuilder();
            UIEventBuilder updateEvents = new UIEventBuilder();

            rebuildCommandList(update, updateEvents);

            sendUpdate(update, updateEvents, false);
            return;
        }

        // back
        if (ACTION_BACK.equalsIgnoreCase(data.action)) {
            if (backPage != null) {
                player.getPageManager().openCustomPage(ref, store, backPage);
            }
            return;
        }

        if (ACTION_SAVE.equalsIgnoreCase(data.action)) {

            CrateItem item = crate.getItems().get(itemIndex);

            item.setItemId(cachedItemId);
            item.setName(cachedRewardName);
            item.setAmount(cachedAmount);

            // cachedChance is times10
            item.setChance(cachedChance / 10.0f);

            item.setCommands(new ArrayList<>(commands));

            plugin.getCrateManager().saveCrates();

//            player.sendMessage(Message.raw("Saved crate reward: " + item.getName()));
            NotificationUtil.sendNotification(
                    player.getPlayerRef().getPacketHandler(),
                    Message.raw("Saved crate reward: " + item.getName())
            );

            if (backPage != null) {
                player.getPageManager().openCustomPage(ref, store, backPage);
            }
        }
    }

    private void rebuildCommandList(UICommandBuilder commandsBuilder, UIEventBuilder events) {
        commandsBuilder.clear("#CommandList");

        if (commands.isEmpty()) {
            commandsBuilder.appendInline("#CommandList",
                    "Label { Text: \"(No commands added)\"; Style: (FontSize: 12, TextColor: #9fb3c8); }"
            );
            return;
        }

        for (int i = 0; i < commands.size(); i++) {
            commandsBuilder.append("#CommandList", COMMAND_ROW_LAYOUT);

            String selector = "#CommandList[" + i + "]";
            commandsBuilder.set(selector + " #CommandText.Text", (i + 1) + ". " + commands.get(i));

            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    selector + " #DeleteButton",
                    EventData.of(KEY_ACTION, ACTION_DELETE_COMMAND)
                            .append(KEY_INDEX, String.valueOf(i)),
                    false
            );
        }
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    public static class EventDataPayload {
        public String action;
        public String index;

        public String itemId;
        public String rewardName;

        public Integer amount;
        public Integer chance;

        public String command;

        public String itemIdSearch;
        public String itemIdSelected;
    }
}
