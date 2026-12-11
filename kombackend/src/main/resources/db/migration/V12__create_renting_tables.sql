-- Create tenancy_applications table
CREATE TABLE tenancy_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    applicant_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    start_date DATE NULL,
    occupants INT NULL,
    note TEXT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    decided_by BIGINT NULL,
    decided_at TIMESTAMP NULL,
    reason TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_applicant FOREIGN KEY (applicant_id) REFERENCES users(id),
    CONSTRAINT fk_applications_room FOREIGN KEY (room_id) REFERENCES rooms(id),
    CONSTRAINT fk_applications_decider FOREIGN KEY (decided_by) REFERENCES users(id)
);

CREATE INDEX idx_apps_applicant ON tenancy_applications (applicant_id);
CREATE INDEX idx_apps_status ON tenancy_applications (status);
CREATE INDEX idx_apps_room ON tenancy_applications (room_id);

-- Create tenancies table
CREATE TABLE tenancies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    monthly_rent DECIMAL(15,2) NULL,
    security_deposit DECIMAL(15,2) NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ACTIVE',
    agreement_url VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tenancies_room FOREIGN KEY (room_id) REFERENCES rooms(id),
    CONSTRAINT fk_tenancies_tenant FOREIGN KEY (tenant_id) REFERENCES users(id)
);

CREATE INDEX idx_tenancies_room ON tenancies (room_id);
CREATE INDEX idx_tenancies_tenant ON tenancies (tenant_id);
CREATE INDEX idx_tenancies_status ON tenancies (status);

-- Create assets tables for Assets module
CREATE TABLE assets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    asset_tag VARCHAR(100) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    category VARCHAR(50) NULL,
    location VARCHAR(500) NULL,
    serial_number VARCHAR(100) NULL,
    purchase_date DATE NULL,
    purchase_price DECIMAL(15,2) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    assigned_to_id BIGINT NULL,
    assigned_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_assets_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT uq_assets_tag UNIQUE (asset_tag)
);

CREATE INDEX idx_assets_owner ON assets (owner_id);
CREATE INDEX idx_assets_status ON assets (status);
CREATE INDEX idx_assets_category ON assets (category);

CREATE TABLE asset_rents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    monthly_rent DECIMAL(15,2) NULL,
    security_deposit DECIMAL(15,2) NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ACTIVE',
    agreement_url VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_asset_rents_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
    CONSTRAINT fk_asset_rents_tenant FOREIGN KEY (tenant_id) REFERENCES users(id)
);

CREATE INDEX idx_asset_rents_asset ON asset_rents (asset_id);
CREATE INDEX idx_asset_rents_tenant ON asset_rents (tenant_id);
CREATE INDEX idx_asset_rents_status ON asset_rents (status);

CREATE TABLE asset_metadata (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    manufacturer VARCHAR(100) NULL,
    model VARCHAR(100) NULL,
    warranty_period_months INT NULL,
    warranty_expiry_date DATE NULL,
    maintenance_schedule TEXT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_asset_metadata_asset FOREIGN KEY (asset_id) REFERENCES assets(id)
);

CREATE INDEX idx_asset_metadata_asset ON asset_metadata (asset_id);