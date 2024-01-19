CREATE TABLE ecom_users
(
    id       BIGINT AUTO_INCREMENT NOT NULL,
    email    VARCHAR(255)          NULL,
    password VARCHAR(255)          NULL,
    CONSTRAINT pk_ecom_users PRIMARY KEY (id)
);

CREATE TABLE ecom_users_roles
(
    ecom_users_id BIGINT NOT NULL,
    roles_id      BIGINT NOT NULL,
    CONSTRAINT pk_ecom_users_roles PRIMARY KEY (ecom_users_id, roles_id)
);

CREATE TABLE `role`
(
    id     BIGINT AUTO_INCREMENT NOT NULL,
    `role` VARCHAR(255)          NULL,
    CONSTRAINT pk_role PRIMARY KEY (id)
);

CREATE TABLE session
(
    id             BIGINT AUTO_INCREMENT NOT NULL,
    token          VARCHAR(255)          NULL,
    expired_at     datetime              NULL,
    started_at     datetime              NULL,
    user_id        BIGINT                NULL,
    session_status TINYINT              NULL,
    CONSTRAINT pk_session PRIMARY KEY (id)
);

ALTER TABLE session
    ADD CONSTRAINT FK_SESSION_ON_USER FOREIGN KEY (user_id) REFERENCES ecom_users (id);

ALTER TABLE ecom_users_roles
    ADD CONSTRAINT fk_ecouserol_on_role FOREIGN KEY (roles_id) REFERENCES `role` (id);

ALTER TABLE ecom_users_roles
    ADD CONSTRAINT fk_ecouserol_on_user FOREIGN KEY (ecom_users_id) REFERENCES ecom_users (id);