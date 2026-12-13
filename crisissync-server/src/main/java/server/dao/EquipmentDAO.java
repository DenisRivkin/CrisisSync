package server.dao;

import common.entity.Equipment;
import common.entity.EquipmentStatus;
import common.entity.EquipmentType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL on the Equipment table (class diagram, server.dao). PreparedStatement ONLY.
 * The SQL strings are public so that EquipmentController can show them in the audit log
 * (defense steps 2 and 3: "the server log shows the SELECT / the UPDATE").
 */
public class EquipmentDAO {

    private static final String COLUMNS =
            "equipment_id, equipment_type, status, current_station_id, engine_hours, last_status_update, version";

    public static final String SELECT_ALL_SQL =
            "SELECT " + COLUMNS + " FROM Equipment ORDER BY equipment_id";
    public static final String SELECT_BY_TYPE_SQL =
            "SELECT " + COLUMNS + " FROM Equipment WHERE equipment_type = ? ORDER BY equipment_id";
    public static final String SELECT_BY_ID_SQL =
            "SELECT " + COLUMNS + " FROM Equipment WHERE equipment_id = ?";

    /** Used when the new status is ReservedForTask: only an Available item with the seen version can be reserved. */
    public static final String RESERVE_SQL =
            "UPDATE Equipment SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1 "
            + "WHERE equipment_id = ? AND status = 'Available' AND version = ?";
    /** Used for every other status change: the version check alone prevents lost updates. */
    public static final String UPDATE_SQL =
            "UPDATE Equipment SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1 "
            + "WHERE equipment_id = ? AND version = ?";

    private final DBConnector db;

    public EquipmentDAO(DBConnector db) {
        this.db = db;
    }

    /** READ: all equipment, or only one type when {@code filter} is not null. */
    public List<Equipment> findAll(EquipmentType filter) throws SQLException {
        String sql = filter == null ? SELECT_ALL_SQL : SELECT_BY_TYPE_SQL;
        List<Equipment> items = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filter != null) {
                ps.setString(1, filter.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    /** @return the row with this id read on the given connection (not closed here), or null. */
    public Equipment findById(Connection conn, int equipmentId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID_SQL)) {
            ps.setInt(1, equipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * THE race-condition guard (ARCHITECTURE.md 7.2 - 7.4): ONE atomic UPDATE, no SELECT first, no synchronized.
     * InnoDB serializes concurrent UPDATEs on the same row, so only one of them can still match the version.
     * @return 1 = this request won the lock, 0 = another station changed the row first.
     */
    public int updateOptimistic(Connection conn, int equipmentId, EquipmentStatus newStatus,
                                int newStationId, int expectedVersion) throws SQLException {
        String sql = sqlFor(newStatus);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.dbLabel());
            ps.setInt(2, newStationId);
            ps.setInt(3, equipmentId);
            ps.setInt(4, expectedVersion);
            return ps.executeUpdate();
        }
    }

    /** The UPDATE used for this status (also shown in the audit log). */
    public static String sqlFor(EquipmentStatus newStatus) {
        return newStatus == EquipmentStatus.ReservedForTask ? RESERVE_SQL : UPDATE_SQL;
    }

    private Equipment mapRow(ResultSet rs) throws SQLException {
        Timestamp changed = rs.getTimestamp("last_status_update");
        return new Equipment(
                rs.getInt("equipment_id"),
                EquipmentType.valueOf(rs.getString("equipment_type")),
                statusFromDbLabel(rs.getString("status")),
                rs.getInt("current_station_id"),
                rs.getInt("engine_hours"),
                changed != null ? changed.toLocalDateTime() : null,
                rs.getInt("version"));
    }

    private static EquipmentStatus statusFromDbLabel(String label) {
        for (EquipmentStatus s : EquipmentStatus.values()) {
            if (s.dbLabel().equals(label)) {
                return s;
            }
        }
        throw new IllegalStateException("Unknown equipment status in DB: " + label);
    }
}
