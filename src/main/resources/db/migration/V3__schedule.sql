-- Custody patterns (vårdnadsmönster). The pattern with the latest effective_from on or before a date applies.
create table custody_pattern (
    id                 bigserial primary key,
    blocks             integer[] not null,
    start_date         date      not null,
    effective_from     date      not null unique,
    shopping_preferred text      not null,
    shopping_fallback  text      not null
);
