CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE citizens (
    id UUID PRIMARY KEY,
    phone_number VARCHAR(13) NOT NULL UNIQUE,
    preferred_language VARCHAR(2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,
    phone_number VARCHAR(13) NOT NULL,
    purpose VARCHAR(10) NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    preferred_language VARCHAR(2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ
);

CREATE INDEX idx_otp_challenges_phone_created
    ON otp_challenges (phone_number, created_at);

CREATE TABLE civic_reports (
    id UUID PRIMARY KEY,
    citizen_id UUID NOT NULL REFERENCES citizens (id),
    category VARCHAR(20) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    location VARCHAR(200) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude DOUBLE PRECISION NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    accuracy DOUBLE PRECISION NOT NULL CHECK (accuracy > 0),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    location_geog geography(Point, 4326)
        GENERATED ALWAYS AS (
            ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography
        ) STORED
);

CREATE INDEX idx_civic_reports_citizen_updated
    ON civic_reports (citizen_id, updated_at DESC);

CREATE INDEX idx_civic_reports_location_geog
    ON civic_reports USING GIST (location_geog);

CREATE TABLE report_photos (
    id UUID PRIMARY KEY,
    report_id UUID NOT NULL REFERENCES civic_reports (id) ON DELETE CASCADE,
    storage_key VARCHAR(80) NOT NULL UNIQUE,
    content_type VARCHAR(32) NOT NULL,
    file_size BIGINT NOT NULL CHECK (file_size > 0 AND file_size <= 5242880),
    sort_order INTEGER NOT NULL CHECK (sort_order BETWEEN 0 AND 4),
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (report_id, sort_order)
);

CREATE TABLE report_status_history (
    id UUID PRIMARY KEY,
    report_id UUID NOT NULL REFERENCES civic_reports (id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(500),
    changed_by UUID REFERENCES citizens (id),
    changed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_report_status_history_report_changed
    ON report_status_history (report_id, changed_at);
