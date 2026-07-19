CREATE DATABASE IF NOT EXISTS operation_oracle
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE operation_oracle;

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(512) NOT NULL,
    birth_place VARCHAR(150) NOT NULL,
    birth_date DATE NOT NULL,
    birth_time TIME NOT NULL,
    birth_zone_id VARCHAR(80) NOT NULL,
    beijing_birth_datetime DATETIME NULL,
    bazi VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_users_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fortunes (
    fortune_id INT NOT NULL,
    fortune_category ENUM('good', 'medium', 'bad') NOT NULL,
    poem TEXT NOT NULL,
    PRIMARY KEY (fortune_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fortune_readings (
    reading_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    fortune_id INT NOT NULL,
    interest_codes VARCHAR(255) NOT NULL,
    response_language VARCHAR(20) NOT NULL,
    bazi_snapshot VARCHAR(255) NOT NULL,
    interpretation MEDIUMTEXT NOT NULL,
    is_mock BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (reading_id),
    KEY idx_fortune_readings_user_created (user_id, created_at),
    KEY idx_fortune_readings_fortune (fortune_id),
    CONSTRAINT fk_fortune_readings_user
        FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT fk_fortune_readings_fortune
        FOREIGN KEY (fortune_id) REFERENCES fortunes (fortune_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
