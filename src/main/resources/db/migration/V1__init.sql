create table users (
    id bigint generated always as identity primary key,
    email varchar(255) not null,
    created_at timestamptz not null,
    constraint users_email_unique unique (email)
);

-- One seed user. Login arrives in a later stage.
insert into users (email, created_at)
values ('${seed_user_email}', timestamptz '2026-01-01T00:00:00Z');

create table accounts (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    name varchar(80) not null,
    type varchar(16) not null,
    currency varchar(3) not null,
    created_at timestamptz not null,
    constraint accounts_user_fk foreign key (user_id) references users (id),
    constraint accounts_user_name_unique unique (user_id, name),
    constraint accounts_type_check check (type in ('CASH', 'BANK')),
    constraint accounts_currency_check check (currency = 'TRY'),
    constraint accounts_name_not_blank check (char_length(btrim(name)) > 0)
);

create table categories (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    name varchar(80) not null,
    kind varchar(16) not null,
    created_at timestamptz not null,
    constraint categories_user_fk foreign key (user_id) references users (id),
    constraint categories_user_kind_name_unique unique (user_id, kind, name),
    constraint categories_kind_check check (kind in ('INCOME', 'EXPENSE')),
    constraint categories_name_not_blank check (char_length(btrim(name)) > 0)
);

create table payments (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    account_id bigint not null,
    category_id bigint not null,
    amount numeric(19, 2) not null,
    direction varchar(16) not null,
    occurred_on date not null,
    description varchar(255),
    created_at timestamptz not null,
    constraint payments_user_fk foreign key (user_id) references users (id),
    constraint payments_account_fk foreign key (account_id) references accounts (id),
    constraint payments_category_fk foreign key (category_id) references categories (id),
    constraint payments_amount_positive check (amount > 0),
    constraint payments_direction_check check (direction in ('INCOME', 'EXPENSE'))
);

create index payments_user_account_occurred_idx on payments (user_id, account_id, occurred_on);
create index payments_user_category_occurred_idx on payments (user_id, category_id, occurred_on);
