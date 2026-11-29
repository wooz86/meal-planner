-- When and how a weekly menu was accepted: by the button (MANUAL) or the day after its shopping day (AUTOMATIC).
alter table weekly_menu
    add column accepted_at  timestamptz,
    add column accepted_how text check (accepted_how in ('MANUAL', 'AUTOMATIC'));
