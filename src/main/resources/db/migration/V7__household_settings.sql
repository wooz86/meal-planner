-- The household's planning settings as one document. There is only one household.
create table household_settings (
    id       integer primary key check (id = 1),
    settings jsonb not null
);
