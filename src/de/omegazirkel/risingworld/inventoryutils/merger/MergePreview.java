package de.omegazirkel.risingworld.inventoryutils.merger;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import net.risingworld.api.definitions.Items.Modifier;
import net.risingworld.api.objects.Inventory.SlotType;

public record MergePreview(List<Modifier> lowest, int total, int stacks) {
    public MergePreview {
        lowest = List.copyOf(lowest);
    }

    public boolean ambiguous() {
        return lowest.size() > 1;
    }

    public record Properties(short type, int variant, float value, short status, int durability, int limit) {}
    public record Slot(SlotType area, int index) {}
    public record Source(Slot slot, Properties properties, Modifier modifier, int count) {}

    // definitions.db, modifiers: ascending (tier, damage, defense). Each group
    // shares all three values. Distinct names in one group have no tie-breaker.
    private static int rank(Modifier modifier) {
        return switch (modifier) {
            case Broken -> -7;
            case Shoddy -> -6;
            case Blunt -> -5;
            case Shameful -> -4;
            case Cringy, Cheesy, Miserable -> -3;
            case Terrible -> -2;
            case Crude, Weak -> -1;
            case Boring -> 0;
            case Questionable -> 1;
            case Normal -> 2;
            case Acceptable -> 3;
            case Unspectacular, Ordinary -> 4;
            case Nice -> 5;
            case Improved, Sharp -> 6;
            case Robust -> 7;
            case Strong, Amazing, Impressive -> 8;
            case Superior, Appealing -> 9;
            case Powerful -> 10;
            case Merciless, Ruthless, Flawless -> 11;
            case Unique -> 12;
            case Epic -> 13;
            case Legendary -> 14;
            case Godly -> 15;
            default -> Integer.MIN_VALUE;
        };
    }

    public static Optional<MergePreview> calculate(List<Source> sources) {
        if (sources.size() < 2 || sources.size() > 3) return Optional.empty();
        Properties expected = sources.getFirst().properties();
        int limit = expected.limit();
        if (limit < 2 || !Float.isFinite(expected.value())) return Optional.empty();
        var slots = new HashSet<Slot>();
        var modifiers = new java.util.LinkedHashSet<Modifier>();
        int minimum = Integer.MAX_VALUE;
        long total = 0;
        for (Source source : sources) {
            Slot slot = source.slot();
            if ((slot.area() != SlotType.Inventory && slot.area() != SlotType.Quickslot)
                    || slot.index() < 0 || !slots.add(slot) || !expected.equals(source.properties())
                    || source.count() < 1 || source.count() > limit || source.modifier() == null)
                return Optional.empty();
            int grade = rank(source.modifier());
            if (grade == Integer.MIN_VALUE) return Optional.empty();
            modifiers.add(source.modifier());
            minimum = Math.min(minimum, grade);
            total += source.count();
        }
        if (modifiers.size() < 2 || total > Integer.MAX_VALUE) return Optional.empty();
        // Preserve left-to-right order so the prompt and delivery agree on ties.
        int lowestGrade = minimum;
        var lowest = modifiers.stream().filter(m -> rank(m) == lowestGrade).toList();
        return Optional.of(new MergePreview(lowest, (int) total, (int) Math.ceilDiv(total, limit)));
    }
}
