-- ============================================================
-- Migration: V2__franchisee_profile_schema.sql
-- Franchisee Profile & Store Registration schema for Naturals FMS.
--
-- Design notes:
--   • franchisees     – one-to-one with users (enforced via UNIQUE on user_id).
--                       Stores profile info: type (INDIVIDUAL/COMPANY), PAN,
--                       address, DOB (INDIVIDUAL), company_reg_number (COMPANY).
--   • firms           – one-to-many from franchisees. Carries GST, PAN, bank
--                       details required for compliance. franchisee_id is the
--                       CURRENT owner; ownership transfers are logged to
--                       franchisee_ownership_history — never overwrite silently.
--   • salons          – no direct firm_id column. Current firm is always
--                       derived from salon_firm_history WHERE end_date IS NULL.
--                       This models the business reality that a salon can
--                       change firms over time with a full audit trail.
--   • salon_firm_history           – append-only. Closing a row sets end_date;
--                                   opening a new row begins the next assignment.
--   • franchisee_ownership_history – same append-only pattern for firm ownership
--                                   transfers. Never mutate history rows.
--   • agreements      – linked to firm, with optional salon_id override for
--                       salon-specific terms. No service/controller yet; table
--                       is here to anchor FK from future modules.
--   • profile_documents  – generic entity-type/entity-id document store.
--                          document_type discriminates purpose (PAN_CARD, GST_CERTIFICATE, etc.)
--   • profile_section_status  – one row per (franchisee, section). Tracks
--                               DRAFT / SUBMITTED / VERIFIED / REJECTED per section.
--   • important_dates – single mechanism for all date-based reminders
--                       (birthdays, anniversaries, agreement/licence expiry).
--                       Actual notification dispatch is out of scope here.
--
-- H2 / MySQL compatibility: VARCHAR + CHECK constraints used throughout;
-- no MySQL ENUM. All CHECK constraints are enforced on MySQL 8 and H2 2.x.
-- ============================================================

-- ── Franchisees ───────────────────────────────────────────────────────────────
CREATE TABLE franchisees (
    id                          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id                     BIGINT       NOT NULL,
    franchisee_type             VARCHAR(20)  NOT NULL,
    pan_number                  VARCHAR(10)  NULL,
    date_of_birth               DATE         NULL,
    company_registration_number VARCHAR(100) NULL,
    address_line1               VARCHAR(255) NULL,
    address_line2               VARCHAR(255) NULL,
    city                        VARCHAR(100) NULL,
    state                       VARCHAR(100) NULL,
    pincode                     VARCHAR(10)  NULL,
    country                     VARCHAR(100) NOT NULL DEFAULT 'India',
    -- consent covering all relation entries in this profile submission
    relations_consent_given     BOOLEAN      NOT NULL DEFAULT FALSE,
    overall_status              VARCHAR(20)  NOT NULL DEFAULT 'INCOMPLETE',
    created_at                  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_franchisees_user_id  UNIQUE (user_id),
    CONSTRAINT fk_franchisees_user     FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_franchisees_type    CHECK (franchisee_type IN ('INDIVIDUAL', 'COMPANY')),
    CONSTRAINT chk_franchisees_status  CHECK (overall_status  IN ('INCOMPLETE', 'ONBOARDED'))
);

CREATE INDEX idx_franchisees_user_id ON franchisees (user_id);
CREATE INDEX idx_franchisees_status  ON franchisees (overall_status);

-- ── Franchisee Relations ──────────────────────────────────────────────────────
-- Generic relation list: name + relation_type are mandatory per entry.
-- date_of_birth, anniversary_date, phone are optional — feed the reminder engine.
CREATE TABLE franchisee_relations (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    franchisee_id    BIGINT       NOT NULL,
    name             VARCHAR(200) NOT NULL,
    relation_type    VARCHAR(30)  NOT NULL,
    date_of_birth    DATE         NULL,
    anniversary_date DATE         NULL,
    phone            VARCHAR(20)  NULL,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_relations_franchisee FOREIGN KEY (franchisee_id) REFERENCES franchisees (id),
    CONSTRAINT chk_relation_type CHECK (relation_type IN (
        'SPOUSE', 'CHILD', 'PARENT', 'SIBLING', 'EMERGENCY_CONTACT', 'OTHER'
    ))
);

CREATE INDEX idx_relations_franchisee ON franchisee_relations (franchisee_id);

-- ── Firms ─────────────────────────────────────────────────────────────────────
-- franchisee_id is the CURRENT owner. Transfers are logged to
-- franchisee_ownership_history before updating this column.
CREATE TABLE firms (
    id                   BIGINT       AUTO_INCREMENT PRIMARY KEY,
    franchisee_id        BIGINT       NOT NULL,
    name                 VARCHAR(200) NOT NULL,
    firm_type            VARCHAR(30)  NOT NULL,
    gst_number           VARCHAR(15)  NULL,
    pan_number           VARCHAR(10)  NULL,
    bank_account_number  VARCHAR(30)  NULL,
    bank_ifsc            VARCHAR(11)  NULL,
    bank_account_holder  VARCHAR(200) NULL,
    bank_name            VARCHAR(100) NULL,
    address_line1        VARCHAR(255) NULL,
    address_line2        VARCHAR(255) NULL,
    city                 VARCHAR(100) NULL,
    state                VARCHAR(100) NULL,
    pincode              VARCHAR(10)  NULL,
    country              VARCHAR(100) NOT NULL DEFAULT 'India',
    created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_firms_franchisee FOREIGN KEY (franchisee_id) REFERENCES franchisees (id),
    CONSTRAINT chk_firm_type CHECK (firm_type IN (
        'PROPRIETORSHIP', 'PARTNERSHIP', 'PRIVATE_LIMITED', 'LLP'
    ))
);

CREATE INDEX idx_firms_franchisee ON firms (franchisee_id);

-- ── Salons ────────────────────────────────────────────────────────────────────
-- No direct firm_id — current firm is always derived from salon_firm_history
-- WHERE end_date IS NULL. This supports full firm-transfer audit history.
CREATE TABLE salons (
    id                 BIGINT         AUTO_INCREMENT PRIMARY KEY,
    name               VARCHAR(200)   NOT NULL,
    address_line1      VARCHAR(255)   NULL,
    address_line2      VARCHAR(255)   NULL,
    city               VARCHAR(100)   NULL,
    state              VARCHAR(100)   NULL,
    pincode            VARCHAR(10)    NULL,
    country            VARCHAR(100)   NOT NULL DEFAULT 'India',
    area_sqft          DECIMAL(10, 2) NULL,
    inauguration_date  DATE           NULL,
    created_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Salon ↔ Firm History ──────────────────────────────────────────────────────
-- Append-only. end_date IS NULL means this is the current assignment.
-- Only one row per salon may have end_date IS NULL at any time
-- (enforced at application layer — a partial unique index on MySQL would
-- require a generated column, so enforcement lives in the service).
CREATE TABLE salon_firm_history (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    salon_id   BIGINT       NOT NULL,
    firm_id    BIGINT       NOT NULL,
    start_date DATE         NOT NULL,
    end_date   DATE         NULL,
    reason     VARCHAR(500) NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sfh_salon FOREIGN KEY (salon_id) REFERENCES salons (id),
    CONSTRAINT fk_sfh_firm  FOREIGN KEY (firm_id)  REFERENCES firms  (id)
);

CREATE INDEX idx_sfh_salon    ON salon_firm_history (salon_id);
CREATE INDEX idx_sfh_firm     ON salon_firm_history (firm_id);
CREATE INDEX idx_sfh_end_date ON salon_firm_history (end_date);

-- ── Franchisee Ownership History ─────────────────────────────────────────────
-- Records every firm ownership transfer. Append-only — never mutate a row.
-- approved_by references users.id (nullable if not yet formally approved).
CREATE TABLE franchisee_ownership_history (
    id                      BIGINT       AUTO_INCREMENT PRIMARY KEY,
    firm_id                 BIGINT       NOT NULL,
    old_franchisee_id       BIGINT       NOT NULL,
    new_franchisee_id       BIGINT       NOT NULL,
    transfer_date           DATE         NOT NULL,
    reason                  VARCHAR(500) NOT NULL,
    approved_by             BIGINT       NULL,
    supporting_document_ref VARCHAR(500) NULL,
    created_at              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_foh_firm             FOREIGN KEY (firm_id)           REFERENCES firms        (id),
    CONSTRAINT fk_foh_old_franchisee   FOREIGN KEY (old_franchisee_id) REFERENCES franchisees  (id),
    CONSTRAINT fk_foh_new_franchisee   FOREIGN KEY (new_franchisee_id) REFERENCES franchisees  (id),
    CONSTRAINT fk_foh_approved_by      FOREIGN KEY (approved_by)       REFERENCES users        (id)
);

CREATE INDEX idx_foh_firm ON franchisee_ownership_history (firm_id);

-- ── Agreements ────────────────────────────────────────────────────────────────
-- Linked to a firm; salon_id is nullable — NULL means the agreement applies
-- to all salons currently under that firm. Service/controller not built yet;
-- table is here to anchor FKs from future modules.
CREATE TABLE agreements (
    id             BIGINT       AUTO_INCREMENT PRIMARY KEY,
    firm_id        BIGINT       NOT NULL,
    salon_id       BIGINT       NULL,
    agreement_type VARCHAR(50)  NOT NULL,
    start_date     DATE         NOT NULL,
    end_date       DATE         NULL,
    status         VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    terms_text     TEXT         NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_agreements_firm  FOREIGN KEY (firm_id)  REFERENCES firms  (id),
    CONSTRAINT fk_agreements_salon FOREIGN KEY (salon_id) REFERENCES salons (id),
    CONSTRAINT chk_agreement_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'TERMINATED', 'PENDING'))
);

CREATE INDEX idx_agreements_firm  ON agreements (firm_id);
CREATE INDEX idx_agreements_salon ON agreements (salon_id);

-- ── Profile Documents ─────────────────────────────────────────────────────────
-- Generic entity-type/entity-id document store. Every document is tied to
-- a specific claim (entity_type + entity_id + document_type).
-- uploaded_by / verified_by reference users.id (stored as plain FKs).
CREATE TABLE profile_documents (
    id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
    entity_type   VARCHAR(50)  NOT NULL,
    entity_id     BIGINT       NOT NULL,
    document_type VARCHAR(100) NOT NULL,
    file_url      VARCHAR(500) NOT NULL,
    uploaded_by   BIGINT       NOT NULL,
    uploaded_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verified      BOOLEAN      NOT NULL DEFAULT FALSE,
    verified_by   BIGINT       NULL,
    verified_at   DATETIME     NULL,
    CONSTRAINT fk_docs_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id),
    CONSTRAINT fk_docs_verified_by FOREIGN KEY (verified_by) REFERENCES users (id)
);

CREATE INDEX idx_docs_entity ON profile_documents (entity_type, entity_id);

-- ── Profile Section Status ────────────────────────────────────────────────────
-- One row per (franchisee, section). Tracks workflow state per section.
-- UNIQUE on (franchisee_id, section_name) — one status row per section per franchisee.
-- rejection_reason is mandatory when status = REJECTED (enforced at app layer).
CREATE TABLE profile_section_status (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    franchisee_id    BIGINT       NOT NULL,
    section_name     VARCHAR(30)  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    rejection_reason VARCHAR(1000) NULL,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by       BIGINT       NULL,
    CONSTRAINT uq_section_status     UNIQUE (franchisee_id, section_name),
    CONSTRAINT fk_pss_franchisee     FOREIGN KEY (franchisee_id) REFERENCES franchisees (id),
    CONSTRAINT fk_pss_updated_by     FOREIGN KEY (updated_by)    REFERENCES users       (id),
    CONSTRAINT chk_section_name      CHECK (section_name IN (
        'FRANCHISEE_INFO', 'RELATIONS', 'FIRMS', 'SALONS'
    )),
    CONSTRAINT chk_section_status    CHECK (status IN (
        'DRAFT', 'SUBMITTED', 'VERIFIED', 'REJECTED'
    ))
);

CREATE INDEX idx_pss_franchisee ON profile_section_status (franchisee_id);

-- ── Important Dates ───────────────────────────────────────────────────────────
-- Single mechanism for all date-based reminders: birthdays, anniversaries,
-- agreement/licence expiry. Actual notification dispatch (WhatsApp/SMS/email)
-- is out of scope — stub only. findDueWithinNextNDays queries this table.
CREATE TABLE important_dates (
    id                BIGINT       AUTO_INCREMENT PRIMARY KEY,
    entity_type       VARCHAR(50)  NOT NULL,
    entity_id         BIGINT       NOT NULL,
    date_type         VARCHAR(50)  NOT NULL,
    date_value        DATE         NOT NULL,
    recurrence        VARCHAR(10)  NOT NULL DEFAULT 'YEARLY',
    notify_days_before INT         NOT NULL DEFAULT 7,
    notify_channel    VARCHAR(50)  NOT NULL DEFAULT 'EMAIL',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_recurrence     CHECK (recurrence     IN ('YEARLY', 'ONCE')),
    CONSTRAINT chk_notify_channel CHECK (notify_channel IN ('EMAIL', 'SMS', 'WHATSAPP'))
);

CREATE INDEX idx_important_dates_entity    ON important_dates (entity_type, entity_id);
CREATE INDEX idx_important_dates_date      ON important_dates (date_value);
