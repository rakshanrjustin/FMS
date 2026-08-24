-- ============================================================
-- Migration: V3__profile_section_history.sql
-- Appends a history table that records every status transition
-- for a profile section, including the old status, new status,
-- who made the change, the reason (mandatory for rejections),
-- and the timestamp. Retrofitted for all transitions, not just
-- verified → rejected, so the record is complete from this point.
-- ============================================================

CREATE TABLE profile_section_status_history (
    id               BIGINT        AUTO_INCREMENT PRIMARY KEY,
    franchisee_id    BIGINT        NOT NULL,
    section_name     VARCHAR(30)   NOT NULL,
    old_status       VARCHAR(20)   NOT NULL,
    new_status       VARCHAR(20)   NOT NULL,
    changed_by       BIGINT        NOT NULL,
    reason           VARCHAR(1000) NULL,
    changed_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pssh_franchisee FOREIGN KEY (franchisee_id) REFERENCES franchisees (id),
    CONSTRAINT fk_pssh_changed_by FOREIGN KEY (changed_by)    REFERENCES users       (id),
    CONSTRAINT chk_pssh_section   CHECK (section_name IN (
        'FRANCHISEE_INFO', 'RELATIONS', 'FIRMS', 'SALONS'
    )),
    CONSTRAINT chk_pssh_old_status CHECK (old_status IN (
        'DRAFT', 'SUBMITTED', 'VERIFIED', 'REJECTED'
    )),
    CONSTRAINT chk_pssh_new_status CHECK (new_status IN (
        'DRAFT', 'SUBMITTED', 'VERIFIED', 'REJECTED'
    ))
);

CREATE INDEX idx_pssh_franchisee_section
    ON profile_section_status_history (franchisee_id, section_name);
CREATE INDEX idx_pssh_changed_at
    ON profile_section_status_history (changed_at);
