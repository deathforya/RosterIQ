ALTER TABLE brand_process_rules ADD COLUMN shift_start TIME;
ALTER TABLE brand_process_rules ADD COLUMN shift_end TIME;
ALTER TABLE brand_process_rules ADD CONSTRAINT ck_brand_process_shift_hours CHECK (
    (shift_start IS NULL AND shift_end IS NULL)
    OR (shift_start IS NOT NULL AND shift_end IS NOT NULL AND shift_start < shift_end)
);
