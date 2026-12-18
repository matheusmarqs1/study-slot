alter table users
    add column password_hash varchar(255) not null,
    add column role varchar(20) not null default 'USER',
    add constraint users_role_check
        check (role in ('USER', 'ADMIN'));