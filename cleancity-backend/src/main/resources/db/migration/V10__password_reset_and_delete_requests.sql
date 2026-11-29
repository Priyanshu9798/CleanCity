CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES cc_users(id),
    INDEX ix_password_reset_user (user_id),
    INDEX ix_password_reset_expiry (expires_at)
) ENGINE=InnoDB;

CREATE TABLE account_deletion_requests (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    reason VARCHAR(500) NULL,
    status VARCHAR(32) NOT NULL,
    requested_at TIMESTAMP(6) NOT NULL,
    resolved_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_account_deletion_user FOREIGN KEY (user_id) REFERENCES cc_users(id),
    INDEX ix_account_deletion_user (user_id),
    INDEX ix_account_deletion_status (status)
) ENGINE=InnoDB;
