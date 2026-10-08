create table password_change_codes (
    id bigint generated always as identity primary key,
    user_id bigint not null,
    code_hash varchar(255) not null,
    expires_at timestamptz not null,
    failed_attempts int not null,
    created_at timestamptz not null,
    constraint password_change_codes_user_fk foreign key (user_id) references users (id),
    constraint password_change_codes_user_unique unique (user_id),
    constraint password_change_codes_attempts_check check (failed_attempts >= 0)
);
