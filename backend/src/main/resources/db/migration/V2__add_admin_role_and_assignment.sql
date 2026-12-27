ALTER TABLE citizens
    ADD COLUMN account_role VARCHAR(16) NOT NULL DEFAULT 'CITIZEN'
        CHECK (account_role IN ('CITIZEN', 'ADMIN'));

ALTER TABLE civic_reports
    ADD COLUMN assigned_team VARCHAR(20)
        CHECK (assigned_team IS NULL OR assigned_team IN ('ROADS', 'SANITATION', 'ELECTRICAL', 'WATER'));
