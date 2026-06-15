CREATE SEQUENCE IF NOT EXISTS audit_log_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE audit_log
(
    id             BIGINT                      NOT NULL,
    action         VARCHAR(50)                 NOT NULL,
    transaction_id BIGINT,
    user_id        BIGINT                      NOT NULL,
    username       VARCHAR(50)                 NOT NULL,
    ip_address     VARCHAR(50),
    details        VARCHAR(500),
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_audit_log PRIMARY KEY (id)
);

CREATE INDEX idx_audit_log_transaction_id ON audit_log (transaction_id);
CREATE INDEX idx_audit_log_user_id ON audit_log (user_id);
CREATE INDEX idx_audit_log_created_at ON audit_log (created_at);

ALTER TABLE transaction
    ADD COLUMN description_encrypted VARCHAR(500);

ALTER TABLE transaction
    ADD COLUMN has_sensitive_info BOOLEAN DEFAULT FALSE NOT NULL;

ALTER TABLE transaction
    ALTER COLUMN description TYPE VARCHAR(100);

INSERT INTO public.role (id, "type") VALUES (3, 'ROLE_AUDITOR');

SELECT setval('role_seq', max(id)) FROM public.role;
