package de.omegazirkel.risingworld.inventoryutils.merger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.sql.SQLException;
import java.util.function.Function;
import de.omegazirkel.risingworld.inventoryutils.merger.MergeJournal.*;
import static de.omegazirkel.risingworld.inventoryutils.merger.MergeJournal.Phase.*;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.Source;

/** One synchronous attempt on the game thread. Never retries an uncertain write. */
public final class InventoryMerge {
    public enum Result { NONE, SUCCESS, STALE, RESTORED, UNCERTAIN }
    public interface Slots {
        Source read(int index);
        void write(int index, Source expected, Source target);
    }

    private final MergeJournal journal;
    // Native inventory callbacks may re-enter this service on the same thread.
    private final java.util.Set<Integer> active = new java.util.HashSet<>();

    public InventoryMerge(MergeJournal journal) { this.journal = journal; }

    public static List<Source> outputs(List<Source> inputs, MergePreview plan) {
        var result = new ArrayList<Source>();
        int remaining = plan.total();
        for (Source input : inputs) {
            if (remaining == 0) break;
            int count = Math.min(input.properties().limit(), remaining);
            result.add(new Source(input.slot(), input.properties(), plan.lowest().getFirst(), count));
            remaining -= count;
        }
        return List.copyOf(result);
    }

    public Result execute(int player, List<Source> inputs, Slots slots) {
        if (!active.add(player)) return Result.STALE;
        try {
            return consume(player, List.copyOf(inputs), slots);
        } finally {
            active.remove(player);
        }
    }

    private Result consume(int player, List<Source> inputs, Slots slots) {
        var preview = MergePreview.calculate(inputs);
        if (preview.isEmpty() || player <= 0) return Result.STALE;
        Entry entry = null;
        try {
            if (journal.load(player) != null) return Result.UNCERTAIN;
            var payload = new Payload(inputs, outputs(inputs, preview.get()));
            if (!matches(slots, payload.inputs(), inputs.size(), 0)) return Result.STALE;
            entry = journal.prepare(player, payload);
            entry = journal.advance(entry, CONSUMING, 0);
            for (int i = 0; i < inputs.size(); i++) {
                slots.write(i, inputs.get(i), null);
                if (slots.read(i) != null) throw new IllegalStateException("Removal not verified");
                entry = journal.advance(entry, CONSUMING, i + 1);
            }
            if (!matches(slots, List.of(), inputs.size(), 0)) return quarantine(entry);
            entry = journal.advance(entry, CONSUMED, 0);
            return deliver(entry, slots, 0);
        } catch (SQLException | RuntimeException | LinkageError failure) {
            report(player, failure);
            if (entry == null) return Result.UNCERTAIN;
            // Re-read durable progress. Never retry a delivery that might already have succeeded.
            return reconcile(player, ignored -> slots);
        }
    }

    public Result recover(int player, Function<List<Source>, Slots> open) {
        if (!active.add(player)) return Result.NONE;
        try {
            return reconcile(player, open);
        } finally {
            active.remove(player);
        }
    }

    private Result reconcile(int player, Function<List<Source>, Slots> open) {
        Entry entry = null;
        try {
            entry = journal.load(player);
            if (entry == null) return Result.NONE;
            if (entry.phase() == RECOVERY_REQUIRED) return Result.UNCERTAIN;
            if (entry.phase() == COMPLETED) {
                journal.complete(entry);
                return Result.NONE;
            }
            var inputs = entry.payload().inputs();
            var outputs = entry.payload().outputs();
            var plan = MergePreview.calculate(inputs);
            if (plan.isEmpty() || !outputs(inputs, plan.get()).equals(outputs)) return quarantine(entry);
            Slots slots = open.apply(inputs);
            int size = inputs.size();
            int step = entry.step();
            if (matches(slots, inputs, size, 0)) {
                journal.complete(entry);
                return Result.RESTORED;
            }
            if (entry.phase() == CONSUMING || entry.phase() == RESTORING) {
                // Only a verified, contiguous prefix may be restored.
                if (step < 1 || step > size || !matches(slots, inputs, size, step)) return quarantine(entry);
                while (step > 0) {
                    entry = journal.advance(entry, RESTORING, step);
                    int index = --step;
                    slots.write(index, null, inputs.get(index));
                    if (!inputs.get(index).equals(slots.read(index))) return quarantine(entry);
                    entry = journal.advance(entry, RESTORING, step);
                }
                if (!matches(slots, inputs, size, 0)) return quarantine(entry);
                journal.complete(entry);
                return Result.RESTORED;
            }
            if (entry.phase() == CONSUMED && matches(slots, List.of(), size, 0))
                return deliver(entry, slots, 0);
            if (entry.phase() == DELIVERING && step >= 0 && step < outputs.size()
                    && matches(slots, outputs.subList(0, step + 1), size, 0))
                return deliver(entry, slots, step + 1);
            return quarantine(entry);
        } catch (SQLException | RuntimeException | LinkageError failure) {
            report(player, failure);
            return quarantine(entry);
        }
    }

    private Result deliver(Entry entry, Slots slots, int start) throws SQLException {
        var outputs = entry.payload().outputs();
        for (int i = start; i < outputs.size(); i++) {
            entry = journal.advance(entry, DELIVERING, i);
            slots.write(i, null, outputs.get(i));
            if (!outputs.get(i).equals(slots.read(i))) return quarantine(entry);
        }
        if (!matches(slots, outputs, entry.payload().inputs().size(), 0)) return quarantine(entry);
        journal.complete(entry);
        return Result.SUCCESS;
    }

    private static boolean matches(Slots slots, List<Source> expected, int size, int emptyPrefix) {
        for (int i = 0; i < size; i++) {
            Source target = i < emptyPrefix || i >= expected.size() ? null : expected.get(i);
            if (!Objects.equals(target, slots.read(i))) return false;
        }
        return true;
    }

    private Result quarantine(Entry entry) {
        if (entry != null) {
            System.err.println("OZ Inventory Utils requires review: " + entry.id() + " player=" + entry.player()
                    + " phase=" + entry.phase() + " step=" + entry.step());
            try {
                journal.advance(entry, RECOVERY_REQUIRED, entry.step());
            } catch (SQLException failure) {
                report(entry.player(), failure);
            }
        }
        return Result.UNCERTAIN;
    }

    private static void report(int player, Throwable failure) {
        System.err.println("OZ Inventory Utils player=" + player + " merge error: " + failure);
    }
}
