package de.omegazirkel.risingworld.inventoryutils.merger;

import com.google.gson.Gson;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import de.omegazirkel.risingworld.inventoryutils.merger.MergePreview.Source;

/** Each transition commits before the next game operation. Never hold a SQL transaction across native calls. */
public final class MergeJournal implements AutoCloseable {
    enum Phase { PREPARED, CONSUMING, RESTORING, CONSUMED, DELIVERING, COMPLETED, RECOVERY_REQUIRED }
    record Payload(List<Source> inputs, List<Source> outputs) {
        Payload {
            inputs = List.copyOf(inputs);
            outputs = List.copyOf(outputs);
        }
    }
    record Entry(String id, int player, Phase phase, int step, Payload payload) {}

    private final Connection db;
    private final Gson gson = new Gson();

    public MergeJournal(Connection connection) {
        db = connection;
        try (var statement = db.createStatement()) {
            if (!db.getAutoCommit()) throw new SQLException("Journal requires autocommit");
            statement.execute("PRAGMA synchronous=FULL");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS inventory_merges (
                        id TEXT PRIMARY KEY, player INTEGER NOT NULL UNIQUE,
                        phase TEXT NOT NULL, step INTEGER NOT NULL, payload TEXT NOT NULL,
                        updated_at INTEGER NOT NULL)
                    """);
        } catch (SQLException failure) {
            close();
            throw new IllegalStateException("Cannot initialize merge journal", failure);
        }
    }

    Entry load(int player) throws SQLException {
        try (var query = db.prepareStatement("SELECT id, phase, step, payload FROM inventory_merges WHERE player=?")) {
            query.setInt(1, player);
            try (var rows = query.executeQuery()) {
                if (!rows.next()) return null;
                return new Entry(rows.getString(1), player, Phase.valueOf(rows.getString(2)),
                        rows.getInt(3), gson.fromJson(rows.getString(4), Payload.class));
            }
        }
    }

    Entry prepare(int player, Payload payload) throws SQLException {
        String id = UUID.randomUUID().toString();
        try (var insert = db.prepareStatement("""
                INSERT INTO inventory_merges(id,player,phase,step,payload,updated_at)
                VALUES(?,?,'PREPARED',0,?,?)
                """)) {
            insert.setString(1, id);
            insert.setInt(2, player);
            insert.setString(3, gson.toJson(payload));
            insert.setLong(4, System.currentTimeMillis());
            if (insert.executeUpdate() != 1) throw new SQLException("Merge not recorded");
        }
        return new Entry(id, player, Phase.PREPARED, 0, payload);
    }

    Entry advance(Entry previous, Phase next, int step) throws SQLException {
        try (var update = db.prepareStatement("""
                UPDATE inventory_merges SET phase=?,step=?,updated_at=? WHERE id=? AND phase=? AND step=?
                """)) {
            update.setString(1, next.name());
            update.setInt(2, step);
            update.setLong(3, System.currentTimeMillis());
            update.setString(4, previous.id());
            update.setString(5, previous.phase().name());
            update.setInt(6, previous.step());
            if (update.executeUpdate() != 1) throw new SQLException("Journal state changed");
        }
        return new Entry(previous.id(), previous.player(), next, step, previous.payload());
    }

    void complete(Entry entry) throws SQLException {
        if (entry.phase() != Phase.COMPLETED) advance(entry, Phase.COMPLETED, entry.step());
        try (var delete = db.prepareStatement("DELETE FROM inventory_merges WHERE id=? AND phase='COMPLETED'")) {
            delete.setString(1, entry.id());
            if (delete.executeUpdate() != 1) throw new SQLException("Journal cleanup failed");
        }
    }

    @Override public void close() {
        try {
            db.close();
        } catch (SQLException failure) {
            throw new IllegalStateException("Cannot close merge journal", failure);
        }
    }
}
