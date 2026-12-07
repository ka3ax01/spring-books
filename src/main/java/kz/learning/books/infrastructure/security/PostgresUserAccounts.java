package kz.learning.books.infrastructure.security;

import kz.learning.books.application.auth.UserAccounts;
import kz.learning.books.domain.auth.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

final class PostgresUserAccounts implements UserAccounts {
    private final JdbcTemplate jdbc;

    PostgresUserAccounts(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS eds_user (
                    id uuid PRIMARY KEY,
                    iin varchar(12) NOT NULL UNIQUE
                )
                """);
    }

    @Override
    public UserAccount findOrCreate(String verifiedIin) {
        // В одной операции: вернуть ID нового аккаунта или существующего по ИИН.
        UUID id = jdbc.queryForObject("""
                INSERT INTO eds_user (id, iin) VALUES (?, ?)
                ON CONFLICT (iin) DO UPDATE SET iin = EXCLUDED.iin
                RETURNING id
                """, UUID.class, UUID.randomUUID(), verifiedIin);
        return new UserAccount(id);
    }
}
