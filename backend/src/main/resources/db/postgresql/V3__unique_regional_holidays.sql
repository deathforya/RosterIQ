UPDATE public_holidays SET region = NULLIF(UPPER(TRIM(region)), '');

CREATE UNIQUE INDEX uk_holiday_date_region ON public_holidays (holiday_date, COALESCE(region, ''));
