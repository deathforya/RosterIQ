CREATE TABLE rosters (
    id UUID NOT NULL PRIMARY KEY,
    roster_month INTEGER NOT NULL,
    roster_year INTEGER NOT NULL,
    brand_id UUID,
    pod_id UUID,
    status VARCHAR(20) NOT NULL,
    generated_at TIMESTAMP,
    created_by UUID,
    total_entries INTEGER NOT NULL DEFAULT 0,
    uncovered_count INTEGER NOT NULL DEFAULT 0,
    issue_count INTEGER NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_rosters_brand FOREIGN KEY (brand_id) REFERENCES brands (id),
    CONSTRAINT fk_rosters_pod FOREIGN KEY (pod_id) REFERENCES pods (id),
    CONSTRAINT fk_rosters_created_by FOREIGN KEY (created_by) REFERENCES user_accounts (id),
    CONSTRAINT ck_rosters_month CHECK (roster_month BETWEEN 1 AND 12),
    CONSTRAINT ck_rosters_status CHECK (status IN ('DRAFT', 'VALIDATED', 'PUBLISHED'))
);

CREATE INDEX idx_rosters_period ON rosters (roster_year, roster_month);
CREATE INDEX idx_rosters_status ON rosters (status);
CREATE INDEX idx_rosters_brand ON rosters (brand_id);
CREATE INDEX idx_rosters_pod ON rosters (pod_id);

CREATE TABLE roster_entries (
    id UUID NOT NULL PRIMARY KEY,
    roster_id UUID NOT NULL,
    employee_id UUID NOT NULL,
    brand_id UUID NOT NULL,
    operational_process_id UUID NOT NULL,
    scheduled_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_roster_entries_roster FOREIGN KEY (roster_id) REFERENCES rosters (id),
    CONSTRAINT fk_roster_entries_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_roster_entries_brand FOREIGN KEY (brand_id) REFERENCES brands (id),
    CONSTRAINT fk_roster_entries_process FOREIGN KEY (operational_process_id) REFERENCES operational_processes (id),
    CONSTRAINT ck_roster_entries_status CHECK (status IN ('SCHEDULED', 'CANCELLED'))
);

CREATE INDEX idx_roster_entries_roster ON roster_entries (roster_id);
CREATE INDEX idx_roster_entries_date ON roster_entries (scheduled_date);
CREATE INDEX idx_roster_entries_employee ON roster_entries (employee_id);
CREATE INDEX idx_roster_entries_brand_process ON roster_entries (brand_id, operational_process_id);

CREATE TABLE roster_issues (
    id UUID NOT NULL PRIMARY KEY,
    roster_id UUID NOT NULL,
    issue_date DATE,
    brand_id UUID,
    operational_process_id UUID,
    issue_code VARCHAR(80) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    resolution_status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_roster_issues_roster FOREIGN KEY (roster_id) REFERENCES rosters (id),
    CONSTRAINT fk_roster_issues_brand FOREIGN KEY (brand_id) REFERENCES brands (id),
    CONSTRAINT fk_roster_issues_process FOREIGN KEY (operational_process_id) REFERENCES operational_processes (id),
    CONSTRAINT ck_roster_issues_severity CHECK (severity IN ('HARD', 'SOFT', 'INFO')),
    CONSTRAINT ck_roster_issues_resolution CHECK (resolution_status IN ('OPEN', 'RESOLVED'))
);

CREATE INDEX idx_roster_issues_roster ON roster_issues (roster_id);
CREATE INDEX idx_roster_issues_date ON roster_issues (issue_date);
