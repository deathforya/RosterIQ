CREATE TABLE user_accounts (
    id UUID NOT NULL PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(40) NOT NULL,
    employee_id UUID,
    enabled BOOLEAN NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_user_accounts_username UNIQUE (username),
    CONSTRAINT fk_user_accounts_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT ck_user_accounts_role CHECK (role IN ('ADMIN', 'OPERATIONS_MANAGER', 'POD_LEAD'))
);

CREATE INDEX idx_user_accounts_employee ON user_accounts (employee_id);
