package com.adventureprefix.storage;

import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.Entitlement;
import com.adventureprefix.model.PlanType;
import com.adventureprefix.model.ReviewStatus;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Shared JDBC implementation for SQLite and MySQL. Uses parameterised statements throughout.
 */
abstract class AbstractSqlStorage implements StorageProvider {

    protected HikariDataSource dataSource;

    protected abstract HikariDataSource buildDataSource();

    @Override
    public void init() throws Exception {
        this.dataSource = buildDataSource();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ent = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS ap_entitlements ("
                             + "owner VARCHAR(36) PRIMARY KEY,"
                             + "plan_id INT NOT NULL,"
                             + "type VARCHAR(16) NOT NULL,"
                             + "purchased_at BIGINT NOT NULL,"
                             + "activated_at BIGINT,"
                             + "expires_at BIGINT,"
                             + "members_csv TEXT,"
                             + "edits_allowed INT NOT NULL)");
             PreparedStatement cp = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS ap_custom_prefix ("
                             + "player VARCHAR(36) PRIMARY KEY,"
                             + "entitlement_owner VARCHAR(36) NOT NULL,"
                             + "template TEXT NOT NULL,"
                             + "status VARCHAR(16) NOT NULL,"
                             + "submitted_at BIGINT NOT NULL,"
                             + "reviewer VARCHAR(36),"
                             + "reviewed_at BIGINT,"
                             + "reject_reason TEXT,"
                             + "edits_used INT NOT NULL,"
                             + "admin_override INT NOT NULL)")) {
            ent.execute();
            cp.execute();
        }
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public void saveEntitlement(Entitlement e) {
        String sql = "INSERT INTO ap_entitlements"
                + "(owner,plan_id,type,purchased_at,activated_at,expires_at,members_csv,edits_allowed)"
                + " VALUES(?,?,?,?,?,?,?,?)"
                + dialectUpsertEntitlement();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.owner().toString());
            ps.setInt(2, e.planId());
            ps.setString(3, e.type().name());
            ps.setLong(4, e.purchasedAt().toEpochMilli());
            setNullableLong(ps, 5, e.activatedAt());
            setNullableLong(ps, 6, e.expiresAt());
            ps.setString(7, Uuids.toCsv(e.members()));
            ps.setInt(8, e.editsAllowed());
            ps.executeUpdate();
        } catch (Exception ex) {
            throw new StorageException("saveEntitlement", ex);
        }
    }

    @Override
    public Optional<Entitlement> getEntitlement(UUID owner) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM ap_entitlements WHERE owner=?")) {
            ps.setString(1, owner.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(readEntitlement(rs));
                }
            }
        } catch (Exception ex) {
            throw new StorageException("getEntitlement", ex);
        }
        return Optional.empty();
    }

    @Override
    public Collection<Entitlement> getAllEntitlements() {
        List<Entitlement> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM ap_entitlements");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readEntitlement(rs));
            }
        } catch (Exception ex) {
            throw new StorageException("getAllEntitlements", ex);
        }
        return list;
    }

    @Override
    public void deleteEntitlement(UUID owner) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM ap_entitlements WHERE owner=?")) {
            ps.setString(1, owner.toString());
            ps.executeUpdate();
        } catch (Exception ex) {
            throw new StorageException("deleteEntitlement", ex);
        }
    }

    @Override
    public void saveCustomPrefix(CustomPrefix c) {
        String sql = "INSERT INTO ap_custom_prefix"
                + "(player,entitlement_owner,template,status,submitted_at,reviewer,reviewed_at,reject_reason,edits_used,admin_override)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?)"
                + dialectUpsertCustomPrefix();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.player().toString());
            ps.setString(2, c.entitlementOwner().toString());
            ps.setString(3, c.template());
            ps.setString(4, c.status().name());
            ps.setLong(5, c.submittedAt().toEpochMilli());
            ps.setString(6, c.reviewer() == null ? null : c.reviewer().toString());
            setNullableLong(ps, 7, c.reviewedAt());
            ps.setString(8, c.rejectReason());
            ps.setInt(9, c.editsUsed());
            ps.setInt(10, c.adminOverride() ? 1 : 0);
            ps.executeUpdate();
        } catch (Exception ex) {
            throw new StorageException("saveCustomPrefix", ex);
        }
    }

    @Override
    public Optional<CustomPrefix> getCustomPrefix(UUID player) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM ap_custom_prefix WHERE player=?")) {
            ps.setString(1, player.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(readCustomPrefix(rs));
                }
            }
        } catch (Exception ex) {
            throw new StorageException("getCustomPrefix", ex);
        }
        return Optional.empty();
    }

    @Override
    public Collection<CustomPrefix> getAllCustomPrefixes() {
        List<CustomPrefix> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM ap_custom_prefix");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readCustomPrefix(rs));
            }
        } catch (Exception ex) {
            throw new StorageException("getAllCustomPrefixes", ex);
        }
        return list;
    }

    @Override
    public void deleteCustomPrefix(UUID player) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM ap_custom_prefix WHERE player=?")) {
            ps.setString(1, player.toString());
            ps.executeUpdate();
        } catch (Exception ex) {
            throw new StorageException("deleteCustomPrefix", ex);
        }
    }

    private Entitlement readEntitlement(ResultSet rs) throws Exception {
        UUID owner = UUID.fromString(rs.getString("owner"));
        Entitlement e = new Entitlement(owner, rs.getInt("plan_id"),
                PlanType.valueOf(rs.getString("type")),
                Instant.ofEpochMilli(rs.getLong("purchased_at")));
        long activated = rs.getLong("activated_at");
        if (!rs.wasNull()) {
            e.activatedAt(Instant.ofEpochMilli(activated));
        }
        long expires = rs.getLong("expires_at");
        if (!rs.wasNull()) {
            e.expiresAt(Instant.ofEpochMilli(expires));
        }
        e.members().addAll(Uuids.fromCsv(rs.getString("members_csv")));
        e.editsAllowed(rs.getInt("edits_allowed"));
        return e;
    }

    private CustomPrefix readCustomPrefix(ResultSet rs) throws Exception {
        CustomPrefix c = new CustomPrefix(
                UUID.fromString(rs.getString("player")),
                UUID.fromString(rs.getString("entitlement_owner")),
                rs.getString("template"),
                Instant.ofEpochMilli(rs.getLong("submitted_at")));
        c.status(ReviewStatus.valueOf(rs.getString("status")));
        String reviewer = rs.getString("reviewer");
        if (reviewer != null) {
            c.reviewer(UUID.fromString(reviewer));
        }
        long reviewedAt = rs.getLong("reviewed_at");
        if (!rs.wasNull()) {
            c.reviewedAt(Instant.ofEpochMilli(reviewedAt));
        }
        c.rejectReason(rs.getString("reject_reason"));
        c.editsUsed(rs.getInt("edits_used"));
        c.adminOverride(rs.getInt("admin_override") != 0);
        return c;
    }

    private static void setNullableLong(PreparedStatement ps, int idx, Instant instant) throws Exception {
        if (instant == null) {
            ps.setNull(idx, java.sql.Types.BIGINT);
        } else {
            ps.setLong(idx, instant.toEpochMilli());
        }
    }

    /** Dialect-specific upsert suffix for entitlements. */
    protected abstract String dialectUpsertEntitlement();

    /** Dialect-specific upsert suffix for custom prefixes. */
    protected abstract String dialectUpsertCustomPrefix();
}
