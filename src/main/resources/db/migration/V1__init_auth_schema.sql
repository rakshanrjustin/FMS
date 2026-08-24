-- ============================================================
-- Migration: V1__init_auth_schema.sql
-- Auth & Identity schema for the Naturals Franchise Management Platform.
--
-- Design notes:
--   • roles  – fixed reference data; never user-managed via API.
--   • users  – admin-provisioned only; no self-signup. status starts as
--               PENDING_ACTIVATION (no password set) until the user
--               activates via /auth/activate. mfa_secret_encrypted stores
--               an AES-256-GCM ciphertext (base64(iv)||base64(ct+tag));
--               null until MFA is enrolled.
--   • user_roles  – simple join table; extra scope columns will be added
--               in a future migration when geography-scoped roles ship.
--   • refresh_tokens  – append-and-revoke only; never soft-deleted.
--               token_hash is SHA-256(raw_token) – raw value never stored.
--               family_id groups a rotation chain; revoked+family_id
--               enables theft detection (revoke entire chain on reuse).
--               replaced_by_token_id traces the rotation chain forward.
--   • user_action_tokens  – shared table for ACTIVATION and PASSWORD_RESET
--               tokens; token_type discriminates. Same hash discipline as
--               refresh_tokens.
--   • login_audit_log  – append-only; user_id is nullable (unknown email
--               attempt). No FK to users intentionally: audit rows must
--               survive user deletion.
--
-- Compatibility: written without MySQL-specific ENUM to remain portable
-- with H2 MySQL-compatibility mode used in integration tests. CHECK
-- constraints enforce the same invariants at the DB level for MySQL 8
-- (where CHECK is enforced) and H2 2.x.
-- ============================================================

CREATE TABLE roles (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    CONSTRAINT uq_roles_name UNIQUE (name)
);

CREATE TABLE users (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    email                 VARCHAR(255) NOT NULL,
    password_hash         VARCHAR(255) NULL,
    full_name             VARCHAR(200) NOT NULL,
    phone_number          VARCHAR(20)  NULL,
    status                VARCHAR(30)  NOT NULL DEFAULT 'PENDING_ACTIVATION',
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          DATETIME     NULL,
    mfa_enabled           BOOLEAN      NOT NULL DEFAULT FALSE,
    mfa_secret_encrypted  VARCHAR(1000) NULL,
    created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email   UNIQUE (email),
    CONSTRAINT chk_users_status CHECK (status IN (
        'PENDING_ACTIVATION', 'ACTIVE', 'LOCKED', 'DISABLED'
    ))
);

CREATE INDEX idx_users_email ON users (email);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

-- refresh_tokens: append-and-revoke only; no soft-delete or update pattern.
-- token_hash     : SHA-256(raw_token) in hex — raw value is never stored.
-- family_id      : UUID string grouping a rotation chain; used to revoke
--                  the entire chain when theft is detected (revoked token reuse).
-- replaced_by_token_id: forward pointer set on the *old* token when it is
--                  rotated; allows the chain to be traversed for audit.
CREATE TABLE refresh_tokens (
    id                   BIGINT  AUTO_INCREMENT PRIMARY KEY,
    user_id              BIGINT  NOT NULL,
    token_hash           VARCHAR(255) NOT NULL,
    family_id            VARCHAR(36)  NOT NULL,
    revoked              BOOLEAN NOT NULL DEFAULT FALSE,
    replaced_by_token_id BIGINT  NULL,
    expires_at           DATETIME NOT NULL,
    created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_tokens_user   ON refresh_tokens (user_id);

-- user_action_tokens: ACTIVATION and PASSWORD_RESET tokens share this table.
-- token_type discriminates the purpose. Same hash discipline as refresh_tokens.
CREATE TABLE user_action_tokens (
    id         BIGINT  AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT  NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    token_type VARCHAR(20)  NOT NULL,
    expires_at DATETIME NOT NULL,
    used       BOOLEAN  NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_action_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_user_action_tokens_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_user_action_tokens_type CHECK (token_type IN ('ACTIVATION', 'PASSWORD_RESET'))
);

-- login_audit_log: append-only. user_id is nullable — an attempt against an
-- unknown email has no user to reference. No FK to users so audit rows survive
-- user modifications. ip_address can hold IPv6 (max 45 chars).
CREATE TABLE login_audit_log (
    id              BIGINT  AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT  NULL,
    email_attempted VARCHAR(255) NOT NULL,
    success         BOOLEAN NOT NULL,
    failure_reason  VARCHAR(100) NULL,
    ip_address      VARCHAR(45)  NOT NULL,
    user_agent      VARCHAR(500) NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_user_id   ON login_audit_log (user_id);
CREATE INDEX idx_audit_log_created   ON login_audit_log (created_at);

-- ── Seed fixed roles ──────────────────────────────────────────────────────────
-- These are the six structural roles the application depends on.
-- They are NOT user-manageable via any API.
-- NOTE: no bootstrap user is seeded here. The very first SUPER_ADMIN must be
-- inserted directly by a DBA at initial deployment (INSERT + activation token
-- generation via the application's /admin/users endpoint by a provisioned admin,
-- or directly into the DB with a known bcrypt hash). This avoids shipping a
-- default credential in any migration file.
INSERT INTO roles (name) VALUES
    ('SUPER_ADMIN'),
    ('CORPORATE_ADMIN'),
    ('STATE_HEAD'),
    ('REGIONAL_MANAGER'),
    ('CLUSTER_MANAGER'),
    ('FRANCHISEE');
