-- Overrides (överstyrningar): a manual day type for a single date, winning over the custody pattern.
create table day_override (
    date     date primary key,
    day_type text not null check (day_type in ('CHILD_DAY', 'CHILD_FREE'))
);
