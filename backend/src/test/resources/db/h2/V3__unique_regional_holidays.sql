UPDATE public_holidays SET region = NULLIF(UPPER(TRIM(region)), '');

ALTER TABLE public_holidays ADD CONSTRAINT uk_holiday_date_region
    UNIQUE NULLS NOT DISTINCT (holiday_date, region);
