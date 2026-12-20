-- A goodwill package ("Kulanzpaket") gets no ticket number: it is called after every numbered ticket,
-- in the order the packages were handed out (distributions_households.id). Packages handed out with a
-- number before lose it, so every goodwill package looks the same. A household's ticket keeps its
-- required number; uc_distributionid_ticketnumber lets any number of goodwill packages hold null.
alter table distributions_households
    alter column ticket_number drop not null;

update distributions_households
set ticket_number = null
where goodwill = true
  and ticket_number is not null;

alter table distributions_households
    drop constraint if exists ck_distributions_households_ticket_number;

alter table distributions_households
    add constraint ck_distributions_households_ticket_number check (
        (goodwill = false and ticket_number is not null)
        or
        (goodwill = true and ticket_number is null)
    );
