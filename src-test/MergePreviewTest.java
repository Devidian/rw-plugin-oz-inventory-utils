import static org.junit.Assert.*;
import static net.risingworld.api.definitions.Items.Modifier.*;

import java.util.List;
import org.junit.Test;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.*;
import net.risingworld.api.definitions.Items.Modifier;
import net.risingworld.api.objects.Inventory.SlotType;

public class MergePreviewTest {
    private static final Properties BASE = new Properties((short) 8, 1, 1f, (short) 2, 100, 64);

    private Source stack(int slot, Modifier modifier, int count) {
        return new Source(new Slot(SlotType.Inventory, slot), BASE, modifier, count);
    }

    @Test public void qualityUsesDefinitionsInsteadOfIds() {
        for (Modifier lower : List.of(Broken, Questionable, Boring)) {
            var a = stack(0, Normal, 1);
            var b = stack(1, lower, 63);
            var expected = new MergePreview(List.of(lower), 64, 1);
            assertEquals(expected, MergePreview.calculate(List.of(a, b)).orElseThrow());
            assertEquals(expected, MergePreview.calculate(List.of(b, a)).orElseThrow());
        }
    }

    @Test public void minimumStackCountNeverNeedsAnotherSlot() {
        for (int total = 3; total <= 192; total++) {
            int a = Math.min(64, total - 2);
            int b = Math.min(64, total - a - 1);
            var input = List.of(stack(0, Epic, a), stack(1, Nice, b), stack(2, Nice, total - a - b));
            var expected = new MergePreview(List.of(Nice), total, (total + 63) / 64);
            assertEquals(expected, MergePreview.calculate(input).orElseThrow());
            assertEquals(expected, MergePreview.calculate(input).orElseThrow());
        }
    }

    @Test public void rejectsDuplicateAndOrdinaryCompaction() {
        var a = stack(0, Improved, 1);
        assertTrue(MergePreview.calculate(List.of(a)).isEmpty());
        for (var b : List.of(stack(0, Normal, 1), stack(1, Improved, 2),
                stack(1, null, 2), stack(1, Epic, 0), stack(1, Epic, 65)))
            assertTrue(MergePreview.calculate(List.of(a, b)).isEmpty());
    }

    @Test public void rejectsDifferentPropertiesAndNonStackableItems() {
        var a = stack(0, Normal, 1);
        var b = stack(1, Epic, 1);
        for (var changed : List.of(new Properties((short) 9, 1, 1, (short) 2, 100, 64),
                new Properties((short) 8, 2, 1, (short) 2, 100, 64),
                new Properties((short) 8, 1, 0, (short) 2, 100, 64),
                new Properties((short) 8, 1, 1, (short) 3, 100, 64),
                new Properties((short) 8, 1, 1, (short) 2, 99, 64),
                new Properties((short) 8, 1, 1, (short) 2, 100, 1))) {
            var other = new Source(b.slot(), changed, Epic, 1);
            assertTrue(MergePreview.calculate(List.of(a, other)).isEmpty());
            if (changed.limit() == 1)
                assertTrue(MergePreview.calculate(List.of(new Source(a.slot(), changed, Normal, 1), other)).isEmpty());
        }
    }

    @Test public void medkitsReportTiedMinimumAndKeepQuantity() {
        var kit = new Properties((short) 154, 0, 0, (short) 0, 0, 4);
        var a = new Source(new Slot(SlotType.Inventory, 8), kit, Ruthless, 1);
        var b = new Source(new Slot(SlotType.Inventory, 9), kit, Legendary, 1);
        var c = new Source(new Slot(SlotType.Inventory, 10), kit, Flawless, 1);
        var result = MergePreview.calculate(List.of(a, b, c)).orElseThrow();
        assertTrue(result.ambiguous());
        assertEquals(new MergePreview(List.of(Ruthless, Flawless), 3, 1), result);
        assertEquals(new MergePreview(List.of(Ruthless), 2, 1),
                MergePreview.calculate(List.of(b, a)).orElseThrow());
    }

    @Test public void equalHigherModifiersDoNotObscureUniqueMinimum() {
        var sources = List.of(stack(1, Sharp, 1), stack(2, Improved, 2), stack(3, Normal, 4));
        assertEquals(new MergePreview(List.of(Normal), 7, 1), MergePreview.calculate(sources).orElseThrow());
    }
}
