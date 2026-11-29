-- Ticked shopping list lines, shared by every device. The quantity is kept so a ticked line still shows
-- what was bought after the menu changes and no longer needs it.
create table shopping_tick (
    menu_id  bigint not null references weekly_menu (id) on delete cascade,
    item     text   not null,
    unit     text   not null default '',
    quantity numeric,
    primary key (menu_id, item, unit)
);
