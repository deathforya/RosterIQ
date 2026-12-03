ALTER TABLE leave_requests ADD COLUMN reviewed_by_account UUID;
ALTER TABLE leave_requests ADD CONSTRAINT fk_leave_reviewer_account
    FOREIGN KEY (reviewed_by_account) REFERENCES user_accounts (id);
