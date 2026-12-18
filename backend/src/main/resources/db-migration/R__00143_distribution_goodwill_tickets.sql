-- A goodwill package ("Kulanzpaket"): a ticket handed to someone who is not (yet) a registered household,
-- e.g. a newcomer who did not bring the documents for the registration. It gets a ticket number like any
-- household, so it is called on the ticket monitor and listed on the Kundenliste, but it belongs to no
-- household. It records how many persons (and infants) it is for and the name and birth date of
-- whoever received it - so check-in can tell whether that person already got one before. The name is
-- never printed on the Kundenliste or shown on the ticket monitor, and GoodwillRecipientRetentionService
-- clears it once the distribution is older than tafeladmin.goodwillDeletion.retentionTime (1 year).
alter table distributions_households
    alter column household_id drop not null;

alter table distributions_households
    add column if not exists goodwill boolean not null default false;

alter table distributions_households
    add column if not exists goodwill_person_count integer;

alter table distributions_households
    add column if not exists goodwill_infant_count integer;

alter table distributions_households
    add column if not exists goodwill_firstname varchar(100);

alter table distributions_households
    add column if not exists goodwill_lastname varchar(100);

alter table distributions_households
    add column if not exists goodwill_birth_date date;

alter table distributions_households
    drop constraint if exists ck_distributions_households_goodwill;

alter table distributions_households
    add constraint ck_distributions_households_goodwill check (
        (goodwill = false and household_id is not null and goodwill_person_count is null and goodwill_infant_count is null
            and goodwill_firstname is null and goodwill_lastname is null and goodwill_birth_date is null)
        or
        (goodwill = true and household_id is null and goodwill_person_count >= 1
            and goodwill_infant_count >= 0 and goodwill_infant_count <= goodwill_person_count)
    );

-- earlier goodwill packages of the same person are looked up by a fuzzy name comparison at check-in,
-- which no index can serve - this one keeps that to the goodwill rows that still carry a name
drop index if exists ix_distributions_households_goodwill_lastname;
create index if not exists ix_distributions_households_goodwill_recipient
    on distributions_households (distribution_id)
    where goodwill = true and goodwill_lastname is not null;

alter table distributions_statistics
    add column if not exists count_goodwill_packages integer not null default 0;

alter table distributions_statistics
    add column if not exists count_goodwill_persons integer not null default 0;
