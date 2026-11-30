-- A ticked line now means the household already has it at home. A ticked line the menu no longer needs leaves
-- the list, so the quantity remembered at tick time is not needed.
alter table shopping_tick drop column quantity;
