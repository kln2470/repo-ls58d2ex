package com.adventureprefix.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class MySqlStorage extends AbstractSqlStorage {

    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;
    private final int poolSize;

    public MySqlStorage(String host, int port, String database, String username, String password, int poolSize) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.username = username;
        this.password = password;
        this.poolSize = Math.max(1, poolSize);
    }

    @Override
    protected HikariDataSource buildDataSource() {
        HikariConfig config = new HikariConfig();
        config.setPoolName("AdventurePrefix-MySQL");
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useUnicode=true&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci"
                + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(poolSize);
        config.setConnectionInitSql("SET NAMES utf8mb4");
        return new HikariDataSource(config);
    }

    @Override
    protected String dialectUpsertEntitlement() {
        return " ON DUPLICATE KEY UPDATE"
                + " plan_id=VALUES(plan_id),type=VALUES(type),purchased_at=VALUES(purchased_at),"
                + "activated_at=VALUES(activated_at),expires_at=VALUES(expires_at),"
                + "members_csv=VALUES(members_csv),edits_allowed=VALUES(edits_allowed)";
    }

    @Override
    protected String dialectUpsertCustomPrefix() {
        return " ON DUPLICATE KEY UPDATE"
                + " entitlement_owner=VALUES(entitlement_owner),template=VALUES(template),"
                + "status=VALUES(status),submitted_at=VALUES(submitted_at),reviewer=VALUES(reviewer),"
                + "reviewed_at=VALUES(reviewed_at),reject_reason=VALUES(reject_reason),"
                + "edits_used=VALUES(edits_used),admin_override=VALUES(admin_override)";
    }
}
