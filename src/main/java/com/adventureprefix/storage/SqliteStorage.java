package com.adventureprefix.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;

public final class SqliteStorage extends AbstractSqlStorage {

    private final File file;

    public SqliteStorage(File file) {
        this.file = file;
    }

    @Override
    protected HikariDataSource buildDataSource() {
        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        HikariConfig config = new HikariConfig();
        config.setPoolName("AdventurePrefix-SQLite");
        config.setDriverClassName("org.sqlite.JDBC");
        config.setJdbcUrl("jdbc:sqlite:" + file.getAbsolutePath());
        config.setMaximumPoolSize(1); // SQLite: single writer
        return new HikariDataSource(config);
    }

    @Override
    protected String dialectUpsertEntitlement() {
        return " ON CONFLICT(owner) DO UPDATE SET"
                + " plan_id=excluded.plan_id,type=excluded.type,purchased_at=excluded.purchased_at,"
                + "activated_at=excluded.activated_at,expires_at=excluded.expires_at,"
                + "members_csv=excluded.members_csv,edits_allowed=excluded.edits_allowed";
    }

    @Override
    protected String dialectUpsertCustomPrefix() {
        return " ON CONFLICT(player) DO UPDATE SET"
                + " entitlement_owner=excluded.entitlement_owner,template=excluded.template,"
                + "status=excluded.status,submitted_at=excluded.submitted_at,reviewer=excluded.reviewer,"
                + "reviewed_at=excluded.reviewed_at,reject_reason=excluded.reject_reason,"
                + "edits_used=excluded.edits_used,admin_override=excluded.admin_override";
    }
}
