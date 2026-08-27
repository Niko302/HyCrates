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
import java.util.*;

public class CrateEditUI extends InteractiveCustomUIPage<CrateEditUI.CrateEditEventData> {

    private static final String PAGE_LAYOUT = "Pages/ReliableCrates/CrateEditPage.ui";
    private static final String ENTRY_LAYOUT = "Pages/ReliableCrates/CrateEditItemEntry.ui";

    private static final String KEY_ACTION = "Action";
    private static final String KEY_INDEX = "Index";

    private static final String KEY_SEARCH_QUERY = "@SearchQuery";
    private static final String KEY_SELECTED_ITEM = "@SelectedItem";

    private static final String KEY_KEY_SEARCH = "@KeySearch";
    private static final String KEY_KEY_ITEM = "@KeyItem";
    private static final String KEY_KEY_COUNT = "@KeyCount";

    private static final String ACTION_ADD = "Add";
    private static final String ACTION_EDIT = "Edit";
    private static final String ACTION_SET_KEY = "SetKey";
    private static final String ACTION_UNSET_KEY = "UnsetKey";

    private final Player player;
    private final PlayerRef playerRef;
    private final Crate crate;
    private final ReliableCratesPlugin plugin;

    private String cachedSearchQuery = "";
    private String cachedSelectedItem = "";

    private String cachedKeySearch = "";
    private String cachedKeyItem = "";
    private int cachedKeyCount = 1;

    public static final BuilderCodec<CrateEditEventData> CODEC =
            BuilderCodec.builder(CrateEditEventData.class, CrateEditEventData::new)
                    .addField(new KeyedCodec<>(KEY_ACTION, Codec.STRING), (d, v) -> d.action = v, d -> d.action)
                    .addField(new KeyedCodec<>(KEY_INDEX, Codec.STRING), (d, v) -> d.index = v, d -> d.index)
                    .addField(new KeyedCodec<>(KEY_SEARCH_QUERY, Codec.STRING), (d, v) -> d.searchQuery = v, d -> d.searchQuery)
                    .addField(new KeyedCodec<>(KEY_SELECTED_ITEM, Codec.STRING), (d, v) -> d.selectedItem = v, d -> d.selectedItem)
                    .addField(new KeyedCodec<>(KEY_KEY_SEARCH, Codec.STRING), (d, v) -> d.keySearch = v, d -> d.keySearch)
                    .addField(new KeyedCodec<>(KEY_KEY_ITEM, Codec.STRING), (d, v) -> d.keyItem = v, d -> d.keyItem)
                    .addField(new KeyedCodec<>(KEY_KEY_COUNT, Codec.INTEGER), (d, v) -> d.keyCount = v, d -> d.keyCount)
                    .build();

    public CrateEditUI(PlayerRef playerRef, Player player, Crate crate, ReliableCratesPlugin plugin) {
        super(playerRef, CustomPageLifetime.CanDismiss, CODEC);
        this.playerRef = playerRef;
        this.player = player;
        this.crate = crate;
        this.plugin = plugin;

        crate.getPhysicalKeyId().ifPresent(id -> cachedKeyItem = id);
        crate.getPhysicalKeyCount().ifPresent(c -> cachedKeyCount = c);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref,
                      @Nonnull UICommandBuilder commands,
                      @Nonnull UIEventBuilder events,
                      @Nonnull Store<EntityStore> store) {

        commands.append(PAGE_LAYOUT);

        commands.set("#ItemSearchInput.Value", cachedSearchQuery);
        buildItemDropdown(commands);

        commands.set("#KeySearchInput.Value", cachedKeySearch);
        commands.set("#KeyCountInput.Value", cachedKeyCount);
        buildKeyDropdown(commands);
        updatePhysicalKeyLabel(commands);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged,
                "#ItemSearchInput",
                EventData.of(KEY_SEARCH_QUERY, "#ItemSearchInput.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged,
                "#ItemSelectDropdown",
                EventData.of(KEY_SELECTED_ITEM, "#ItemSelectDropdown.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.Activating,
                "#AddButton",
                EventData.of(KEY_ACTION, ACTION_ADD)
                        .append(KEY_SELECTED_ITEM, "#ItemSelectDropdown.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged,
                "#KeySearchInput",
                EventData.of(KEY_KEY_SEARCH, "#KeySearchInput.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged,
                "#KeySelectDropdown",
                EventData.of(KEY_KEY_ITEM, "#KeySelectDropdown.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.ValueChanged,
                "#KeyCountInput",
                EventData.of(KEY_KEY_COUNT, "#KeyCountInput.Value"),
                false);

        events.addEventBinding(CustomUIEventBindingType.Activating,
                "#SetKeyButton",
                EventData.of(KEY_ACTION, ACTION_SET_KEY),
                false);

        events.addEventBinding(CustomUIEventBindingType.Activating,
                "#UnsetKeyButton",
                EventData.of(KEY_ACTION, ACTION_UNSET_KEY),
                false);

        buildGrid(commands, events);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref,
                                @Nonnull Store<EntityStore> store,
                                @Nonnull CrateEditEventData data) {

        if (data == null) return;

        if (data.searchQuery != null) {
            cachedSearchQuery = data.searchQuery;
            UICommandBuilder u = new UICommandBuilder();
            buildItemDropdown(u);
            sendUpdate(u, false);
            return;
        }

        if (data.keySearch != null) {
            cachedKeySearch = data.keySearch;
            UICommandBuilder u = new UICommandBuilder();
            buildKeyDropdown(u);
            updatePhysicalKeyLabel(u);
            sendUpdate(u, false);
            return;
        }

        if (data.selectedItem != null) cachedSelectedItem = data.selectedItem;
        if (data.keyItem != null) cachedKeyItem = data.keyItem;
        if (data.keyCount != null) cachedKeyCount = Math.max(1, data.keyCount);

        if (ACTION_UNSET_KEY.equalsIgnoreCase(data.action)) {
            cachedKeyItem = "";
            cachedKeyCount = 1;
            crate.setPhysicalKeyId(null);
            crate.setPhysicalKeyCount(null);

            UICommandBuilder u = new UICommandBuilder();
            u.set("#KeySearchInput.Value", "");
            u.set("#KeyCountInput.Value", 1);
            buildKeyDropdown(u);
            updatePhysicalKeyLabel(u);
            sendUpdate(u, false);

            // player.sendMessage(Message.raw("Physical key requirement cleared."));
            NotificationUtil.sendNotification(
                    player.getPlayerRef().getPacketHandler(),
                    Message.raw("Physical key requirement cleared.")
            );
            return;
        }

        if (ACTION_SET_KEY.equalsIgnoreCase(data.action)) {
            crate.setPhysicalKeyId(cachedKeyItem);
            crate.setPhysicalKeyCount(cachedKeyCount);

            UICommandBuilder u = new UICommandBuilder();
            updatePhysicalKeyLabel(u);
            sendUpdate(u, false);

//            player.sendMessage(Message.raw("Physical key updated."));
            NotificationUtil.sendNotification(
                    player.getPlayerRef().getPacketHandler(),
                    Message.raw("Physical key updated.")
            );
            return;
        }

        if (ACTION_ADD.equalsIgnoreCase(data.action)) {
            if (cachedSelectedItem == null || cachedSelectedItem.isBlank()) return;

            crate.getItems().add(new CrateItem(
                    crate,
                    cachedSelectedItem,
                    cachedSelectedItem,
                    1,
                    0f,
                    List.of(),
                    List.of(
                            "give {player} " + cachedSelectedItem + " --quantity={amount}"
                    )
            ));

            UICommandBuilder u = new UICommandBuilder();
            UIEventBuilder e = new UIEventBuilder();
            buildGrid(u, e);
            sendUpdate(u, e, false);
            return;
        }

        if (ACTION_EDIT.equalsIgnoreCase(data.action) && data.index != null) {
            int idx;
            try {
                idx = Integer.parseInt(data.index);
            } catch (NumberFormatException ignored) {
                return;
            }

            if (idx < 0 || idx >= crate.getItems().size()) return;

            player.getPageManager().openCustomPage(
                    ref,
                    store,
                    new CrateEditItemUI(playerRef, player, plugin, this, crate, idx)
            );
        }
    }

    /* ---------------- HELPERS ---------------- */

    private void buildItemDropdown(UICommandBuilder commands) {
        buildDropdown(commands, "#ItemSelectDropdown", cachedSearchQuery,
                id -> cachedSelectedItem = id, () -> cachedSelectedItem);
    }

    private void buildKeyDropdown(UICommandBuilder commands) {
        buildDropdown(commands, "#KeySelectDropdown", cachedKeySearch,
                id -> cachedKeyItem = id, () -> cachedKeyItem);
    }

    private void buildDropdown(UICommandBuilder commands,
                               String selector,
                               String search,
                               java.util.function.Consumer<String> setter,
                               java.util.function.Supplier<String> getter) {

        List<String> ids = new ArrayList<>(ReliableCratesPlugin.ITEMS.keySet());
        String q = search == null ? "" : search.toLowerCase(Locale.ENGLISH);

        List<String> filtered = ids.stream()
                .filter(id -> q.isEmpty() || id.toLowerCase().contains(q))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        if (filtered.isEmpty()) {
            commands.set(selector + ".Entries",
                    List.of(new DropdownEntryInfo(LocalizableString.fromString("(No results)"), "")));
            commands.set(selector + ".Value", "");
            return;
        }

        if (getter.get() == null || !filtered.contains(getter.get())) {
            setter.accept(filtered.get(0));
        }

        List<DropdownEntryInfo> entries = new ArrayList<>();
        for (String id : filtered) {
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(id), id));
        }

        commands.set(selector + ".Entries", entries);
        commands.set(selector + ".Value", getter.get());
    }

    private void updatePhysicalKeyLabel(UICommandBuilder ui) {
        if (crate.getPhysicalKeyId().isEmpty()) {
            ui.set("#PhysicalKeyLabel.Text", "PHYSICAL KEY: Disabled");
        } else {
            ui.set("#PhysicalKeyLabel.Text", "PHYSICAL KEY: (" + crate.getPhysicalKeyId().get() + " x" + crate.getPhysicalKeyCount().orElse(1) + ")");
        }
    }

    private void buildGrid(UICommandBuilder commands, UIEventBuilder events) {
        commands.clear("#ItemGrid");

        final int ITEMS_PER_ROW = 5;
        final int ROW_HEIGHT = 145;

        int rowIndex = -1;
        for (int i = 0; i < crate.getItems().size(); i++) {
            int col = i % ITEMS_PER_ROW;

            if (col == 0) {
                rowIndex++;
                commands.appendInline("#ItemGrid",
                        "Group { LayoutMode: Left; Anchor: (Width: 820, Height: " +
                                ROW_HEIGHT + "); Padding: (Left: 10, Bottom: 10); }");
            }

            commands.append("#ItemGrid[" + rowIndex + "]", ENTRY_LAYOUT);
            String selector = "#ItemGrid[" + rowIndex + "][" + col + "]";

            CrateItem item = crate.getItems().get(i);
            commands.set(selector + " #Icon.ItemId", item.getItemId());
            commands.set(selector + " #RewardNameLabel.Text", item.getName());

            events.addEventBinding(CustomUIEventBindingType.Activating,
                    selector + " #EditButton",
                    EventData.of(KEY_ACTION, ACTION_EDIT)
                            .append(KEY_INDEX, String.valueOf(i)),
                    false);
        }
    }

    public static class CrateEditEventData {
        public String action;
        public String index;
        public String searchQuery;
        public String selectedItem;
        public String keySearch;
        public String keyItem;
        public Integer keyCount;
    }
}
