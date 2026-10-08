alter table accounts
    add column opening_balance numeric(19, 2) not null default 0;

alter table accounts
    add constraint accounts_opening_balance_not_negative check (opening_balance >= 0);
