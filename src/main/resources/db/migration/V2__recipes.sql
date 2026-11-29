-- An item (vara) is what you buy in the shop. Every ingredient points at one.
create table item (
    id   bigserial primary key,
    name text not null unique
);

create table recipe (
    id                  bigserial primary key,
    name                text    not null,
    category            text    check (category in ('meat', 'chicken', 'fish', 'vegetarian')),
    servings            integer not null check (servings > 0),
    servings_defaulted  boolean not null default false,
    total_time_min      integer check (total_time_min >= 0),
    instructions        text    not null default ''
);

-- Tags (märkningar): known ones such as main-course, child-friendly, keeps, and free ones such as taco.
create table recipe_tag (
    recipe_id bigint not null references recipe (id) on delete cascade,
    tag       text   not null,
    primary key (recipe_id, tag)
);

create table ingredient (
    recipe_id bigint  not null references recipe (id) on delete cascade,
    position  integer not null,
    item_id   bigint  not null references item (id),
    quantity  numeric check (quantity > 0),
    unit      text,
    note      text,
    primary key (recipe_id, position)
);
