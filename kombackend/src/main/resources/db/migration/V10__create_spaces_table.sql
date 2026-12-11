-- Create lands table for Spaces module
CREATE TABLE lands (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    manager_id BIGINT NULL,
    name VARCHAR(200) NOT NULL,
    plot_number VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    location_json TEXT NULL,
    size_value DOUBLE NULL,
    size_unit VARCHAR(20) NULL,
    tenure_type VARCHAR(50) NULL,
    land_use VARCHAR(50) NULL,
    description TEXT NULL,
    rent_amount DECIMAL(15,2) NULL,
    deposit_amount DECIMAL(15,2) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lands_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT uq_lands_plot_district UNIQUE (plot_number, district)
);

CREATE INDEX idx_lands_plot_district ON lands (plot_number, district);
CREATE INDEX idx_lands_owner ON lands (owner_id);

-- Create buildings table
CREATE TABLE buildings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    manager_id BIGINT NULL,
    land_id BIGINT NULL,
    name VARCHAR(200) NOT NULL,
    address TEXT NULL,
    location_json TEXT NULL,
    building_type VARCHAR(50) NULL,
    floors INT NULL,
    year_built INT NULL,
    amenities_json TEXT NULL,
    description TEXT NULL,
    rent_amount DECIMAL(15,2) NULL,
    deposit_amount DECIMAL(15,2) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_buildings_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_buildings_land FOREIGN KEY (land_id) REFERENCES lands(id)
);

CREATE INDEX idx_buildings_parent_land ON buildings (land_id);
CREATE INDEX idx_buildings_owner ON buildings (owner_id);

-- Create rooms table
CREATE TABLE rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    manager_id BIGINT NULL,
    building_id BIGINT NULL,
    room_name VARCHAR(100) NOT NULL,
    floor INT NULL,
    room_type VARCHAR(50) NULL,
    size_sqm DOUBLE NULL,
    rent_amount DECIMAL(15,2) NULL,
    rent_period VARCHAR(20) NULL DEFAULT 'MONTHLY',
    deposit_amount DECIMAL(15,2) NULL,
    utilities_included_electricity BOOLEAN NOT NULL DEFAULT FALSE,
    utilities_included_water BOOLEAN NOT NULL DEFAULT FALSE,
    furnished BOOLEAN NOT NULL DEFAULT FALSE,
    features_json TEXT NULL,
    description TEXT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'VACANT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_rooms_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_rooms_building FOREIGN KEY (building_id) REFERENCES buildings(id)
);

CREATE INDEX idx_rooms_building ON rooms (building_id);
CREATE INDEX idx_rooms_owner ON rooms (owner_id);
-- Utility tables
CREATE TABLE meters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    space_kind VARCHAR(20) NOT NULL,
    space_id BIGINT NOT NULL,
    utility VARCHAR(20) NOT NULL,
    meter_number VARCHAR(100) NOT NULL,
    provider VARCHAR(200) NULL,
    mode VARCHAR(20) NOT NULL DEFAULT 'SUBMETER',
    split_rule TEXT NULL,
    unit VARCHAR(20) NOT NULL,
    tariff_id BIGINT NULL,
    opening_reading DECIMAL(15,4) NULL,
    opening_reading_date TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_meters_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT uq_meters_number_utility UNIQUE (meter_number, utility)
);

CREATE INDEX idx_meters_owner ON meters (owner_id);
CREATE INDEX idx_meters_utility_number ON meters (utility, meter_number);
CREATE INDEX idx_meters_status ON meters (status);

CREATE TABLE utility_tariffs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    utility VARCHAR(20) NOT NULL,
    rate_per_unit DECIMAL(15,6) NOT NULL,
    tiers_json TEXT NULL,
    fixed_charge DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    tax_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    effective_from DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tariffs_utility ON utility_tariffs (utility);
CREATE INDEX idx_tariffs_effective ON utility_tariffs (effective_from);

CREATE TABLE meter_readings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    meter_id BIGINT NOT NULL,
    reading_date DATE NOT NULL,
    value DECIMAL(15,4) NOT NULL,
    photo_url TEXT NULL,
    consumption DECIMAL(15,4) NULL,
    consumption_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    confirmed_by BIGINT NULL,
    reason TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_readings_meter FOREIGN KEY (meter_id) REFERENCES meters(id)
);

CREATE INDEX idx_readings_meter ON meter_readings (meter_id);
CREATE INDEX idx_readings_date ON meter_readings (reading_date);
CREATE INDEX idx_readings_status ON meter_readings (status);

-- Bills table in separate migration
