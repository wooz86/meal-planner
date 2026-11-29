-- A weekly menu (veckomeny) per menu period. It starts as a proposal (förslag) and is later accepted.
create table weekly_menu (
    id         bigserial primary key,
    start_date date not null unique,
    end_date   date not null,
    status     text not null check (status in ('PROPOSAL', 'ACCEPTED'))
);

-- Batches (satser): one cooking of a recipe. Which days a batch covers is recorded on the menu days.
create table menu_batch (
    menu_id   bigint  not null references weekly_menu (id) on delete cascade,
    position  integer not null,
    recipe_id bigint  not null references recipe (id),
    primary key (menu_id, position)
);

create table menu_day (
    menu_id        bigint  not null references weekly_menu (id) on delete cascade,
    date           date    not null,
    day_type       text    not null,
    decision       text    not null check (decision in ('RECIPE', 'LEFTOVERS_DAY', 'NO_DINNER')),
    eaters         integer not null check (eaters >= 0),
    batch_position integer,
    markers        text[]  not null default '{}',
    primary key (menu_id, date),
    foreign key (menu_id, batch_position) references menu_batch (menu_id, position)
);
