-- A shopping day moved by hand for a single week: the day the rules give, and the day it moves to.
create table moved_shopping_day (
    original date primary key,
    moved    date not null
);
