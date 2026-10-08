alter table users
    add column role varchar(16) not null default 'USER';

alter table users
    add constraint users_role_check check (role in ('USER', 'ADMIN'));

update users
set role = 'ADMIN'
where email = '${seed_user_email}';
