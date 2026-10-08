alter table users
    drop constraint users_username_unique;

alter table users
    drop column username;

create table monthly_summaries (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    summary_year int not null,
    summary_month int not null,
    total_income numeric(19, 2) not null,
    total_expense numeric(19, 2) not null,
    net_amount numeric(19, 2) not null,
    emailed_at timestamptz,
    created_at timestamptz not null,
    constraint monthly_summaries_user_fk foreign key (user_id) references users (id),
    constraint monthly_summaries_user_period_unique unique (user_id, summary_year, summary_month),
    constraint monthly_summaries_month_check check (summary_month between 1 and 12)
);

create table monthly_summary_lines (
    id bigint generated always as identity primary key,
    monthly_summary_id bigint not null,
    category_id bigint not null,
    category_name varchar(80) not null,
    kind varchar(16) not null,
    total_amount numeric(19, 2) not null,
    constraint monthly_summary_lines_summary_fk foreign key (monthly_summary_id) references monthly_summaries (id) on delete cascade,
    constraint monthly_summary_lines_kind_check check (kind in ('INCOME', 'EXPENSE'))
);

create index monthly_summaries_user_year_month_idx on monthly_summaries (user_id, summary_year desc, summary_month desc);
