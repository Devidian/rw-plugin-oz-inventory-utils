package de.omegazirkel.risingworld.inventoryutils.merger;

import java.sql.DriverManager;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Before;
import org.junit.After;
import static de.omegazirkel.risingworld.inventoryutils.merger.MergeJournal.Phase.*;
import static org.junit.Assert.*;
import static net.risingworld.api.definitions.Items.Modifier.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import de.omegazirkel.risingworld.inventoryutils.merger.InventoryMerge;
import de.omegazirkel.risingworld.inventoryutils.merger.InventoryMerge.Result;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.*;
import net.risingworld.api.objects.Inventory.SlotType;

public class InventoryMergeTest {
    private static final Properties KIT = new Properties((short)154, 0, 0, (short)0, 0, 4);
    private static final List<Source> INPUT = List.of(
            new Source(new Slot(SlotType.Inventory, 8), KIT, Legendary, 1),
            new Source(new Slot(SlotType.Inventory, 9), KIT, Ruthless, 1),
            new Source(new Slot(SlotType.Inventory, 10), KIT, Flawless, 1));

    private static class Fake implements InventoryMerge.Slots {
        final List<Source> state = new ArrayList<>(INPUT);
        int writes;
        int failure = -1;
        boolean after;
        boolean rollbackFails;

        public Source read(int i) { return state.get(i); }

        public void write(int i, Source expected, Source target) {
            assertEquals(expected, read(i));
            writes++;
            if (writes == failure && !after || rollbackFails && writes > failure) throw new IllegalStateException();
            state.set(i, target);
            if (writes == failure && after) throw new IllegalStateException();
        }
    }

    @Test public void medkitsAndReplay() {
        var inv = new Fake();
        assertEquals(Result.SUCCESS, service.execute(7, INPUT, inv));
        assertEquals(new Source(INPUT.getFirst().slot(), KIT, Ruthless, 3), inv.read(0));
        assertNull(inv.read(1));
        assertNull(inv.read(2));
        assertEquals(Result.STALE, service.execute(7, INPUT, inv));
        assertEquals(4, inv.writes);
    }

    @Test public void fullInventoryOverflow() {
        var inv = new Fake();
        inv.state.set(0, new Source(INPUT.getFirst().slot(), KIT, Legendary, 4));
        assertEquals(Result.SUCCESS, service.execute(7, List.copyOf(inv.state), inv));
        assertEquals(4, inv.read(0).count());
        assertEquals(2, inv.read(1).count());
        assertNull(inv.read(2));
    }

    @Test public void rejectsChangedAndDuplicateSlotsBeforeWriting() {
        var inv = new Fake();
        inv.state.set(2, null);
        assertEquals(Result.STALE, service.execute(7, INPUT, inv));
        assertEquals(Result.STALE, service.execute(7, List.of(INPUT.get(0), INPUT.get(0)), inv));
        assertEquals(0, inv.writes);
    }

    private Path file;
    private MergeJournal journal;
    private InventoryMerge service;

    @Before public void setup() throws Exception {
        file = Files.createTempFile("inventory-journal", ".db");
        reopen();
    }

    private void reopen() throws Exception {
        if (journal != null) journal.close();
        journal = new MergeJournal(DriverManager.getConnection("jdbc:sqlite:" + file));
        service = new InventoryMerge(journal);
    }

    @After public void cleanup() throws Exception {
        journal.close();
        Files.delete(file);
    }

    private MergeJournal.Entry prepare(List<Source> inputs) throws Exception {
        var result = InventoryMerge.outputs(inputs, MergePreview.calculate(inputs).orElseThrow());
        return journal.prepare(7, new MergeJournal.Payload(inputs, result));
    }

    @Test public void restoresConfirmedPrefixAfterFailedRemoval() throws Exception {
        var inv = new Fake();
        inv.failure = 3;
        assertEquals(Result.RESTORED, service.execute(7, INPUT, inv));
        assertEquals(INPUT, inv.state);
        assertNull(journal.load(7));
    }

    @Test public void ambiguousRemovalStaysLocked() throws Exception {
        var inv = new Fake();
        inv.failure = 2;
        inv.after = true;
        assertEquals(Result.UNCERTAIN, service.execute(7, INPUT, inv));
        reopen();
        assertEquals(RECOVERY_REQUIRED, journal.load(7).phase());
        assertEquals(INPUT, journal.load(7).payload().inputs());
        assertEquals(Result.UNCERTAIN, service.recover(7, ignored -> inv));
        assertEquals(Result.UNCERTAIN, service.execute(7, INPUT, inv));
        assertEquals(2, inv.writes);
        assertNull(journal.load(8));
    }

    @Test public void failedCompensationIsQuarantined() throws Exception {
        var inv = new Fake();
        inv.failure = 3;
        inv.rollbackFails = true;
        assertEquals(Result.UNCERTAIN, service.execute(7, INPUT, inv));
        assertEquals(RECOVERY_REQUIRED, journal.load(7).phase());
    }

    @Test public void restartBeforeFirstRemoval() throws Exception {
        var inv = new Fake();
        prepare(INPUT);
        assertThrows(java.sql.SQLException.class, () -> prepare(INPUT));
        reopen();
        assertEquals(Result.RESTORED, service.recover(7, ignored -> inv));
        assertEquals(0, inv.writes);
        assertNull(journal.load(7));
    }

    @Test public void restartAfterConsumptionDeliversOnlyOnce() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), CONSUMED, 0);
        java.util.Collections.fill(inv.state, null);
        reopen();
        assertEquals(Result.SUCCESS, service.recover(7, ignored -> inv));
        assertEquals(3, inv.read(0).count());
        reopen();
        assertEquals(Result.NONE, service.recover(7, ignored -> inv));
        assertEquals(1, inv.writes);
    }

    @Test public void restartDuringDeliveryDoesNotRepeatFirstStack() throws Exception {
        var inv = new Fake();
        inv.state.set(0, new Source(INPUT.getFirst().slot(), KIT, Legendary, 4));
        var entry = journal.advance(prepare(inv.state), DELIVERING, 0);
        java.util.Collections.fill(inv.state, null);
        inv.state.set(0, entry.payload().outputs().getFirst());
        reopen();
        assertEquals(Result.SUCCESS, service.recover(7, ignored -> inv));
        assertEquals(1, inv.writes);
        assertEquals(2, inv.read(1).count());
    }

    @Test public void missingDeliveryCannotBeReplayed() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), DELIVERING, 0);
        java.util.Collections.fill(inv.state, null);
        reopen();
        assertEquals(Result.UNCERTAIN, service.recover(7, ignored -> inv));
        assertEquals(0, inv.writes);
        assertEquals(RECOVERY_REQUIRED, journal.load(7).phase());
    }

    @Test public void completedRecordOnlyNeedsCleanup() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), COMPLETED, 0);
        reopen();
        assertEquals(Result.NONE, service.recover(7, ignored -> inv));
        assertEquals(0, inv.writes);
        assertNull(journal.load(7));
    }

    @Test public void unavailableDatabaseDoesNotConsumeItems() {
        var inv = new Fake();
        journal.close();
        assertEquals(Result.UNCERTAIN, service.execute(7, INPUT, inv));
        assertEquals(0, inv.writes);
    }

    @Test public void reentrantCallsCannotReplayTheTransaction() {
        var inv = new Fake() {
            @Override public void write(int i, Source expected, Source target) {
                assertEquals(Result.STALE, service.execute(7, INPUT, this));
                assertEquals(Result.NONE, service.recover(7, ignored -> this));
                super.write(i, expected, target);
            }
        };
        assertEquals(Result.SUCCESS, service.execute(7, INPUT, inv));
        assertEquals(4, inv.writes);
    }

    @Test public void originalWorldSaveTakesPrecedenceOverConsumedMarker() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), CONSUMED, 0);
        reopen();
        assertEquals(Result.RESTORED, service.recover(7, ignored -> inv));
        assertEquals(0, inv.writes);
        assertNull(journal.load(7));
    }

    @Test public void restartAfterPartialConsumptionOnlyReplacesMissingInputs() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), CONSUMING, 1);
        inv.state.set(0, null);
        reopen();
        assertEquals(Result.RESTORED, service.recover(7, ignored -> inv));
        assertEquals(INPUT, inv.state);
        assertEquals(1, inv.writes);
    }

    @Test public void foreignItemInTargetIsNeverOverwritten() throws Exception {
        var inv = new Fake();
        journal.advance(prepare(INPUT), CONSUMED, 0);
        java.util.Collections.fill(inv.state, null);
        inv.state.set(1, INPUT.get(1));
        reopen();
        assertEquals(Result.UNCERTAIN, service.recover(7, ignored -> inv));
        assertEquals(0, inv.writes);
        assertEquals(RECOVERY_REQUIRED, journal.load(7).phase());
    }

    @Test public void exceptionAfterSuccessfulDeliveryIsReconciledWithoutReplay() throws Exception {
        var inv = new Fake();
        inv.failure = 4;
        inv.after = true;
        assertEquals(Result.SUCCESS, service.execute(7, INPUT, inv));
        assertEquals(4, inv.writes);
        assertNull(journal.load(7));
    }
}
