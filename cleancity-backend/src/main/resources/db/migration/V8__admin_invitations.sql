CREATE TABLE admin_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id CHAR(36) NOT NULL,
    invited_by_user_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_admin_invitations_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_admin_invitations_user FOREIGN KEY (user_id)
        REFERENCES cc_users (id),
    CONSTRAINT fk_admin_invitations_inviter FOREIGN KEY (invited_by_user_id)
        REFERENCES cc_users (id),
    INDEX ix_admin_invitations_user_created (user_id, created_at)
) ENGINE=InnoDB;
