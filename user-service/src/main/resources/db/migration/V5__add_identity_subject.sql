ALTER TABLE `user`
    ADD COLUMN `identity_subject` VARCHAR(255) NULL,
    ADD UNIQUE KEY `uk_user_identity_subject` (`identity_subject`);
