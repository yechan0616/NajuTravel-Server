create table user_session
(
    id           uuid primary key,
    user_id      uuid        not null,
    token_hash   bytea       not null,
    last_used_at timestamptz not null,
    expires_at   timestamptz not null,
    created_at   timestamptz not null,
    updated_at   timestamptz not null,
    constraint user_session_user_fk foreign key (user_id) references app_user (id) on delete cascade,
    constraint user_session_token_hash_unique unique (token_hash),
    constraint user_session_token_hash_check check (octet_length(token_hash) = 32)
);

create index user_session_user_id_idx on user_session (user_id);
create index user_session_expires_at_idx on user_session (expires_at);

create table administrator
(
    id              uuid primary key,
    email           varchar(320) not null,
    password_hash   varchar(255) not null,
    failed_sign_ins integer      not null,
    locked_until    timestamptz,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    constraint administrator_email_unique unique (email),
    constraint administrator_email_check check (email = lower(email) and position('@' in email) > 1),
    constraint administrator_failed_sign_ins_check check (failed_sign_ins >= 0)
);

create table admin_session
(
    id               uuid primary key,
    administrator_id uuid        not null,
    token_hash       bytea       not null,
    last_used_at     timestamptz not null,
    expires_at       timestamptz not null,
    created_at       timestamptz not null,
    updated_at       timestamptz not null,
    constraint admin_session_administrator_fk foreign key (administrator_id) references administrator (id) on delete cascade,
    constraint admin_session_token_hash_unique unique (token_hash),
    constraint admin_session_token_hash_check check (octet_length(token_hash) = 32)
);

create index admin_session_administrator_id_idx on admin_session (administrator_id);
create index admin_session_expires_at_idx on admin_session (expires_at);
