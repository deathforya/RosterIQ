CREATE TABLE pods (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    lead_employee_id UUID,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_pods_name UNIQUE (name)
);

CREATE TABLE employees (
    id UUID NOT NULL PRIMARY KEY,
    employee_code VARCHAR(50) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    status VARCHAR(20) NOT NULL,
    pod_id UUID NOT NULL,
    joining_date DATE NOT NULL,
    relieving_date DATE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_employees_code UNIQUE (employee_code),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_pod FOREIGN KEY (pod_id) REFERENCES pods (id),
    CONSTRAINT ck_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_employees_dates CHECK (relieving_date IS NULL OR relieving_date >= joining_date)
);

CREATE INDEX idx_employees_pod_id ON employees (pod_id);
CREATE INDEX idx_employees_status ON employees (status);

CREATE TABLE brands (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    industry VARCHAR(120),
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_brands_name UNIQUE (name),
    CONSTRAINT ck_brands_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_brands_status ON brands (status);

CREATE TABLE operational_processes (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_processes_code UNIQUE (code),
    CONSTRAINT ck_processes_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_processes_status ON operational_processes (status);

CREATE TABLE employee_assignments (
    id UUID NOT NULL PRIMARY KEY,
    employee_id UUID NOT NULL,
    brand_id UUID NOT NULL,
    operational_process_id UUID NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    allocation_percentage INTEGER NOT NULL,
    primary_assignment BOOLEAN NOT NULL,
    status VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_assignments_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_assignments_brand FOREIGN KEY (brand_id) REFERENCES brands (id),
    CONSTRAINT fk_assignments_process FOREIGN KEY (operational_process_id) REFERENCES operational_processes (id),
    CONSTRAINT ck_assignments_allocation CHECK (allocation_percentage BETWEEN 1 AND 100),
    CONSTRAINT ck_assignments_dates CHECK (effective_to IS NULL OR effective_to >= effective_from),
    CONSTRAINT ck_assignments_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'CANCELLED'))
);

CREATE INDEX idx_assignments_employee_from ON employee_assignments (employee_id, effective_from);
CREATE INDEX idx_assignments_brand_process ON employee_assignments (brand_id, operational_process_id);
CREATE INDEX idx_assignments_brand_id ON employee_assignments (brand_id);
CREATE INDEX idx_assignments_process_id ON employee_assignments (operational_process_id);
CREATE INDEX idx_assignments_status ON employee_assignments (status);

CREATE TABLE brand_process_rules (
    id UUID NOT NULL PRIMARY KEY,
    brand_id UUID NOT NULL,
    operational_process_id UUID NOT NULL,
    holiday_policy VARCHAR(40) NOT NULL,
    active BOOLEAN NOT NULL,
    default_minimum_staff INTEGER NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_rules_brand FOREIGN KEY (brand_id) REFERENCES brands (id),
    CONSTRAINT fk_rules_process FOREIGN KEY (operational_process_id) REFERENCES operational_processes (id),
    CONSTRAINT ck_rules_holiday_policy CHECK (holiday_policy IN ('WORK_ON_PUBLIC_HOLIDAYS', 'HOLIDAYS_OFF')),
    CONSTRAINT ck_rules_min_staff CHECK (default_minimum_staff > 0),
    CONSTRAINT ck_rules_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE INDEX idx_rules_brand_process ON brand_process_rules (brand_id, operational_process_id);
CREATE INDEX idx_rules_brand_id ON brand_process_rules (brand_id);
CREATE INDEX idx_rules_process_id ON brand_process_rules (operational_process_id);
CREATE INDEX idx_rules_active ON brand_process_rules (active);

CREATE TABLE brand_process_operating_days (
    brand_process_rule_id UUID NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    CONSTRAINT pk_operating_days PRIMARY KEY (brand_process_rule_id, day_of_week),
    CONSTRAINT fk_operating_days_rule FOREIGN KEY (brand_process_rule_id) REFERENCES brand_process_rules (id),
    CONSTRAINT ck_operating_days_day CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'))
);

CREATE INDEX idx_operating_days_day ON brand_process_operating_days (day_of_week);

CREATE TABLE coverage_requirements (
    id UUID NOT NULL PRIMARY KEY,
    brand_process_rule_id UUID NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    minimum_staff INTEGER NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_coverage_rule FOREIGN KEY (brand_process_rule_id) REFERENCES brand_process_rules (id),
    CONSTRAINT ck_coverage_day CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_coverage_min_staff CHECK (minimum_staff > 0),
    CONSTRAINT ck_coverage_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE INDEX idx_coverage_rule_day ON coverage_requirements (brand_process_rule_id, day_of_week);
CREATE INDEX idx_coverage_rule_id ON coverage_requirements (brand_process_rule_id);

CREATE TABLE employee_weekly_offs (
    id UUID NOT NULL PRIMARY KEY,
    employee_id UUID NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    active BOOLEAN NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_weekly_off_period UNIQUE (employee_id, day_of_week, effective_from),
    CONSTRAINT fk_weekly_off_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT ck_weekly_off_day CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_weekly_off_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE INDEX idx_weekly_off_employee ON employee_weekly_offs (employee_id);
CREATE INDEX idx_weekly_off_active ON employee_weekly_offs (active);

CREATE TABLE employee_availability (
    id UUID NOT NULL PRIMARY KEY,
    employee_id UUID NOT NULL,
    availability_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_availability_employee_date UNIQUE (employee_id, availability_date),
    CONSTRAINT fk_availability_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT ck_availability_status CHECK (status IN ('AVAILABLE', 'UNAVAILABLE'))
);

CREATE INDEX idx_availability_date ON employee_availability (availability_date);

CREATE TABLE leave_requests (
    id UUID NOT NULL PRIMARY KEY,
    employee_id UUID NOT NULL,
    leave_type VARCHAR(30) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    reason VARCHAR(500),
    reviewed_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_leave_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_leave_reviewer FOREIGN KEY (reviewed_by) REFERENCES employees (id),
    CONSTRAINT ck_leave_type CHECK (leave_type IN ('PLANNED_LEAVE', 'SICK_LEAVE', 'COMP_OFF')),
    CONSTRAINT ck_leave_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT ck_leave_dates CHECK (end_date >= start_date)
);

CREATE INDEX idx_leave_employee ON leave_requests (employee_id);
CREATE INDEX idx_leave_status ON leave_requests (status);
CREATE INDEX idx_leave_period ON leave_requests (start_date, end_date);

CREATE TABLE public_holidays (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    holiday_date DATE NOT NULL,
    region VARCHAR(100),
    description VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_holiday_date ON public_holidays (holiday_date);
CREATE INDEX idx_holiday_region_date ON public_holidays (region, holiday_date);

ALTER TABLE pods
    ADD CONSTRAINT fk_pods_lead FOREIGN KEY (lead_employee_id) REFERENCES employees (id);
