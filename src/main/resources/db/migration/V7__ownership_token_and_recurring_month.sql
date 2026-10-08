alter table users
    add column token_version int not null default 1;

-- (id, user_id) must be unique so a foreign key can require the same owner.
create unique index accounts_id_user_unique on accounts (id, user_id);
create unique index categories_id_user_unique on categories (id, user_id);

alter table payments
    add constraint payments_account_same_user_fk
        foreign key (account_id, user_id) references accounts (id, user_id);

alter table payments
    add constraint payments_category_same_user_fk
        foreign key (category_id, user_id) references categories (id, user_id);

alter table recurring_payments
    add constraint recurring_payments_account_same_user_fk
        foreign key (account_id, user_id) references accounts (id, user_id);

alter table recurring_payments
    add constraint recurring_payments_category_same_user_fk
        foreign key (category_id, user_id) references categories (id, user_id);

alter table payments
    add column recurring_payment_id bigint,
    add column applied_year int,
    add column applied_month int;

alter table payments
    add constraint payments_recurring_fk
        foreign key (recurring_payment_id) references recurring_payments (id) on delete set null;

alter table payments
    add constraint payments_applied_month_check check (
        applied_month is null
        or (applied_year is not null and applied_month between 1 and 12)
    );

create unique index payments_recurring_month_unique
    on payments (recurring_payment_id, applied_year, applied_month)
    where recurring_payment_id is not null;
