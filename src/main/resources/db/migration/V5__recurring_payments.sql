create table recurring_payments (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    account_id bigint not null,
    category_id bigint not null,
    amount numeric(19, 2) not null,
    direction varchar(16) not null,
    day_of_month int not null,
    description varchar(255),
    pay_url varchar(2048),
    active boolean not null,
    last_applied_year int,
    last_applied_month int,
    created_at timestamptz not null,
    constraint recurring_payments_user_fk foreign key (user_id) references users (id),
    constraint recurring_payments_account_fk foreign key (account_id) references accounts (id),
    constraint recurring_payments_category_fk foreign key (category_id) references categories (id),
    constraint recurring_payments_amount_positive check (amount > 0),
    constraint recurring_payments_direction_check check (direction in ('INCOME', 'EXPENSE')),
    constraint recurring_payments_day_check check (day_of_month between 1 and 31),
    constraint recurring_payments_last_month_check check (
        last_applied_month is null or last_applied_month between 1 and 12
    )
);

create index recurring_payments_user_idx on recurring_payments (user_id);
create index recurring_payments_active_idx on recurring_payments (active);
