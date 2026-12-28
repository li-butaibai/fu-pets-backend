-- Replace the pet age (age_value + age_unit) with a single birthday date.
-- Existing age data cannot be losslessly converted to a date (month/day unknown), so the columns
-- are dropped and birthday starts NULL (unknown); the owner re-enters the birthday in the profile.
ALTER TABLE pet ADD COLUMN birthday DATE NULL;
ALTER TABLE pet DROP COLUMN age_value;
ALTER TABLE pet DROP COLUMN age_unit;
