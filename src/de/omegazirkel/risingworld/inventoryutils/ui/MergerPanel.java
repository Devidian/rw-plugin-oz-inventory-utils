package de.omegazirkel.risingworld.inventoryutils.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import de.omegazirkel.risingworld.inventoryutils.merger.InventoryMerge;
import de.omegazirkel.risingworld.inventoryutils.merger.SelectedSlots;
import de.omegazirkel.risingworld.inventoryutils.merger.SelectedSlots.Selection;
import de.omegazirkel.risingworld.tools.ServerThreadDispatcher;
import de.omegazirkel.risingworld.tools.ui.AdvancedButton;
import net.risingworld.api.ui.MessageBoxButtons;
import java.util.Arrays;
import de.omegazirkel.risingworld.OZTools;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.*;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.ui.AdvancedButtonFactory;
import de.omegazirkel.risingworld.tools.ui.OZUIElement;
import de.omegazirkel.risingworld.tools.ui.theme.UITheme;
import net.risingworld.api.events.player.ui.PlayerUIElementClickEvent;
import net.risingworld.api.events.player.ui.PlayerUIElementDropItemEvent;
import net.risingworld.api.ui.style.ScaleMode;
import net.risingworld.api.ui.style.StyleKeyword;
import net.risingworld.api.objects.Item;
import net.risingworld.api.objects.Player;
import net.risingworld.api.ui.UIElement;
import net.risingworld.api.ui.UILabel;
import net.risingworld.api.ui.style.Pivot;

final class MergerPanel extends OZUIElement {
    private final AdvancedButton button;
    private final ServerThreadDispatcher dispatcher;
    private final Set<Integer> blocked;
    private final InventoryMerge merger;
    private Object pending;
    private MergePreview plan;
    private final Selection[] selections = new Selection[3];
    private final UIElement[] slots = new UIElement[3];
    private final I18n i18n;
    private final UILabel preview;
    private final Player owner;
    private boolean attached = true;

    MergerPanel(Player player, I18n i18n, ServerThreadDispatcher dispatcher,
                Set<Integer> blocked, InventoryMerge merger) {
        this.merger = merger;
        this.dispatcher = dispatcher;
        this.blocked = blocked;
        this.i18n = i18n;
        owner = player;
        // Inspector extends upwards from 20.5% in the right column.
        setPivot(Pivot.UpperLeft);
        setPosition(78, 42, true);
        setSize(280, 208, false);
        setBorder(1);
        setBorderColor(UITheme.color("panel.border", 0xF2BF4099));
        UITheme.applyBackground(this, "panel.background", 0x10100EF2);
        for (int i = 0; i < 3; i++) addSlot(i);
        preview = label("", 8, 84, 264, 44);
        label(text("warning"), 8, 130, 264, 33);
        button = AdvancedButtonFactory.defaultButton(text("merge"), event -> {
            if (active(event.getPlayer())) dispatcher.dispatch(this::confirm);
        });
        place(button, 8, 168, 264, 32);
        refresh();
    }

    private String text(String key) {
        return i18n.get("tc.merger." + key, owner);
    }

    private void place(UIElement element, int x, int y, int width, int height) {
        element.setPivot(Pivot.UpperLeft);
        element.setPosition(x, y, false);
        element.setSize(width, height, false);
        addChild(element);
    }

    private UILabel label(String value, int x, int y, int width, int height) {
        var label = new UILabel(value);
        label.setFontSize(12);
        label.setRichTextEnabled(false);
        label.setTextWrap(true);
        label.setFontColor(UITheme.color("text.primary", 0xFFFFFFFF));
        place(label, x, y, width, height);
        return label;
    }

    private void addSlot(int index) {
        var target = new UIElement() {
            @Override public void onClick(PlayerUIElementClickEvent event) {
                if (!active(event.getPlayer()) || selections[index] == null) return;
                selections[index] = null;
                refresh();
            }

            @Override public void onDropItem(PlayerUIElementDropItemEvent event) {
                if (!active(event.getPlayer())) return;
                Slot slot = new Slot(event.getInventorySlotType(), event.getInventorySlot());
                selections[index] = read(slot, event.getItem());
                refresh();
                if (selections[index] == null) preview.setText(text("invalid"));
            }
        };
        target.setDroppable(true);
        target.setBorder(1);
        target.setBorderColor(UITheme.color("container.border", 0xF2BF407A));
        target.setBackgroundColor(UITheme.color("input.background", 0x10100EE8));
        target.style.backgroundImageScaleMode.set(ScaleMode.ScaleToFit);
        slots[index] = target;
        place(target, 16 + index * 88, 9, 72, 72);
    }

    private void display(int index, Selection selection) {
        UIElement target = slots[index];
        target.setClickable(selection != null);
        if (selection == null) {
            target.style.backgroundImage.set(StyleKeyword.None);
            target.setTextTooltip(text("drop"));
        } else {
            Item item = selection.handle();
            Source source = selection.snapshot();
            target.style.backgroundImage.set(item.getDefinition().getIcon(item.getVariant()));
            target.setTextTooltip(text("tooltip")
                    .replace("{qty}", Integer.toString(source.count()))
                    .replace("{item}", item.getLocalizedName(OZTools.getPlayerLanguage(owner)))
                    .replace("{mod}", source.modifier().name()));
        }
        target.updateStyle();
    }

    private boolean active(Player player) {
        return attached && pending == null && owner.isConnected() && owner.equals(player);
    }

    private Selection read(Slot slot, Item handle) {
        return SelectedSlots.resolve(owner.getInventory(), slot, handle);
    }

    private void confirm() {
        if (!active(owner) || plan == null) return;
        var shown = plan;
        refresh();
        if (!shown.equals(plan)) return;
        var selected = Arrays.stream(selections).filter(Objects::nonNull).toList();
        var ticket = new Object();
        pending = ticket;
        enable(false);
        try {
            String warning = text("confirm")
                    .replace("{qty}", Integer.toString(plan.total()))
                    .replace("{item}", selected.getFirst().handle().getLocalizedName(OZTools.getPlayerLanguage(owner)))
                    .replace("{mod}", plan.lowest().getFirst().name())
                    .replace("{n}", Integer.toString(plan.stacks()));
            owner.showMessageBox(MessageBoxButtons.Yes_No, text("merge"), warning, 0,
                    answer -> dispatcher.dispatch(() -> finish(ticket, selected, Integer.valueOf(0).equals(answer))));
        } catch (RuntimeException failure) {
            pending = null;
            refresh();
            throw failure;
        }
    }

    private void finish(Object ticket, List<Selection> selected, boolean yes) {
        if (!attached || pending != ticket || !owner.isConnected()) return;
        pending = null;
        if (!yes || owner.isDead() || owner.getInventory() == null || blocked.contains(owner.getDbID())) {
            refresh();
            return;
        }
        var inputs = selected.stream().map(Selection::snapshot).toList();
        var inventory = owner.getInventory();
        Arrays.fill(selections, null);
        plan = null;
        var result = merger.execute(owner.getDbID(), inputs, new SelectedSlots(inventory, selected));
        if (result == InventoryMerge.Result.UNCERTAIN) {
            blocked.add(owner.getDbID());
            System.err.println("OZ Inventory Utils requires inventory review for " + owner.getDbID() + " " + inputs);
        }
        refresh();
        if (result != InventoryMerge.Result.STALE) inventory.syncWithClient();
        preview.setText(text(switch (result) {
            case SUCCESS -> "success";
            case RESTORED -> "restored";
            case UNCERTAIN -> "uncertain";
            case NONE, STALE -> "stale";
        }));
    }

    private void enable(boolean enabled) {
        button.setClickable(enabled);
        button.setOpacity(enabled ? 1f : .5f);
    }

    private void refresh() {
        var sources = new ArrayList<Source>();
        boolean stale = false;
        for (int i = 0; i < selections.length; i++) {
            Selection selection = selections[i];
            if (selection != null && !selection.equals(read(selection.snapshot().slot(), selection.handle()))) {
                selections[i] = null;
                selection = null;
                stale = true;
            }
            display(i, selection);
            if (selection != null) sources.add(selection.snapshot());
        }
        boolean locked = blocked.contains(owner.getDbID());
        plan = stale || locked ? null : MergePreview.calculate(sources).orElse(null);
        enable(plan != null && pending == null);
        if (locked) preview.setText(text("uncertain"));
        else if (stale) preview.setText(text("stale"));
        else if (plan == null) preview.setText(text(sources.size() < 2 ? "hint" : "invalid"));
        else preview.setText(text(plan.ambiguous() ? "tie" : "result")
                .replace("{qty}", Integer.toString(plan.total()))
                .replace("{mod}", plan.lowest().getFirst().name())
                .replace("{n}", Integer.toString(plan.stacks())));
    }

    void detach() {
        attached = false;
        pending = null;
        Arrays.fill(selections, null);
        if (owner.isConnected()) owner.removeUIElement(this);
    }
}
