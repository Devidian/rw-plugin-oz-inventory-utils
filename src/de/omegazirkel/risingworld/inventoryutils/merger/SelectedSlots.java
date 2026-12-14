package de.omegazirkel.risingworld.inventoryutils.merger;

import java.util.List;
import java.util.Objects;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.*;
import net.risingworld.api.objects.Inventory;
import net.risingworld.api.objects.Inventory.SlotType;
import net.risingworld.api.objects.Item;

public final class SelectedSlots implements InventoryMerge.Slots {
    public record Selection(Item handle, Source snapshot) {}
    private final Inventory inventory;
    private final List<Source> sources;
    private final Item[] handles;

    public SelectedSlots(Inventory inventory, List<Selection> selected) {
        this.inventory = inventory;
        sources = selected.stream().map(Selection::snapshot).toList();
        handles = selected.stream().map(Selection::handle).toArray(Item[]::new);
    }

    private SelectedSlots(List<Source> sources, Inventory inventory) {
        this.inventory = inventory;
        this.sources = sources;
        handles = new Item[sources.size()];
        for (int i = 0; i < handles.length; i++) {
            Slot slot = sources.get(i).slot();
            if (slot.index() >= inventory.getSlotCount(slot.area())) throw new IllegalStateException("Missing slot");
            handles[i] = inventory.getItem(slot.index(), slot.area());
        }
    }

    public static SelectedSlots reopen(Inventory inventory, List<Source> sources) {
        return new SelectedSlots(sources, inventory);
    }

    public static Selection resolve(Inventory inv, Slot slot, Item handle) {
        if (inv == null || handle == null || !handle.isValid()
                || slot.area() != SlotType.Inventory && slot.area() != SlotType.Quickslot
                || slot.index() < 0 || slot.index() >= inv.getSlotCount(slot.area())) return null;
        Item item = inv.getItem(slot.index(), slot.area());
        if (item == null || !item.isValid() || !handle.equals(item) || item.getClass() != Item.class
                || item.getDefinition() == null || item.getCustomTooltip() != null
                || item.getMaxStackSize() < 2 || item.getModifier() == null) return null;
        var properties = new Properties(item.getTypeID(), item.getVariant(), item.getValue(),
                item.getStatus(), item.getDurability(), item.getMaxStackSize());
        return new Selection(item, new Source(slot, properties, item.getModifier(), item.getStack()));
    }

    @Override public Source read(int index) {
        Slot slot = sources.get(index).slot();
        if (slot.index() >= inventory.getSlotCount(slot.area())) throw new IllegalStateException("Slot unavailable");
        if (inventory.getItem(slot.index(), slot.area()) == null) return null;
        Selection current = resolve(inventory, slot, handles[index]);
        if (current == null) throw new IllegalStateException("Replaced item");
        return current.snapshot();
    }

    @Override public void write(int index, Source expected, Source target) {
        if (!Objects.equals(expected, read(index))) throw new IllegalStateException("Stale selection");
        Slot slot = sources.get(index).slot();
        if (target == null) {
            if (!inventory.removeItem(slot.index(), slot.area()))
                throw new IllegalStateException("Removal failed");
            return;
        }
        if (expected != null || !slot.equals(target.slot())) throw new IllegalStateException("Occupied destination");
        Properties p = target.properties();
        Item item = inventory.addItemToSlot(p.type(), p.variant(), target.count(), slot.index(), slot.area());
        if (item == null || !item.isValid() || !item.equals(inventory.getItem(slot.index(), slot.area())))
            throw new IllegalStateException("Failed to place stack");
        handles[index] = item;
        if (item.getValue() != p.value()) item.setValue(p.value());
        if (item.getStatus() != p.status()) item.setStatus(p.status());
        if (item.getDurability() != p.durability()) item.setDurability(p.durability());
        if (item.getModifier() != target.modifier()) item.setModifier(target.modifier());
        if (item.getModifier() != target.modifier()) throw new IllegalStateException("Modifier rejected");
        if (item.getStack() != target.count()) throw new IllegalStateException("Quantity rejected");
    }
}
