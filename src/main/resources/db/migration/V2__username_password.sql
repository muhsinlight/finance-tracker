alter table users
    add column username varchar(80),
    add column password_hash varchar(255);

-- Seed: username owner, password "password" (BCrypt)
update users
set username = 'owner',
    password_hash = '$2a$10$.1AjQ1BVArvQzRrJ8DjOgeAbEscxZedYOl4i7h74YKClctD6kk3B.'
where email = '${seed_user_email}';

alter table users
    alter column username set not null,
    alter column password_hash set not null;

alter table users
    add constraint users_username_unique unique (username);
