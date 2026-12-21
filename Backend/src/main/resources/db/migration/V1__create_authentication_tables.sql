-- =====================================================
-- LearnSpace LMS
-- Migration: V1
-- Description: Create authentication and authorization tables
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. USERS TABLE
-- =====================================================

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,

    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,

    profile_image_url TEXT,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_users_email UNIQUE (email),

    CONSTRAINT chk_users_email_normalized
        CHECK (email = LOWER(TRIM(email))),

    CONSTRAINT chk_users_email_not_empty
        CHECK (TRIM(email) <> ''),

    CONSTRAINT chk_users_first_name
        CHECK (TRIM(first_name) <> ''),

    CONSTRAINT chk_users_last_name
        CHECK (TRIM(last_name) <> ''),

    CONSTRAINT chk_users_password_hash
        CHECK (TRIM(password_hash) <> '')
);


-- =====================================================
-- 2. ROLES TABLE
-- =====================================================

CREATE TABLE roles (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),

    CONSTRAINT uk_roles_name UNIQUE (name),

    CONSTRAINT chk_roles_name
        CHECK (
            name = UPPER(TRIM(name))
            AND TRIM(name) <> ''
        )
);


-- =====================================================
-- 3. USER_ROLES TABLE
-- =====================================================

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,

    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_user_roles
        PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id)
        REFERENCES roles(id)
        ON DELETE RESTRICT
);