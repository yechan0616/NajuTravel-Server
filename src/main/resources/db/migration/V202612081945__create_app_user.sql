create table app_user
(
    id               uuid primary key,
    apple_user_id    varchar(255) not null,
    email            varchar(320),
    nickname         varchar(20)  not null,
    profile_image_id uuid,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null,
    constraint app_user_apple_user_id_unique unique (apple_user_id),
    constraint app_user_profile_image_fk foreign key (profile_image_id) references asset (id),
    constraint app_user_nickname_check check (length(btrim(nickname)) between 1 and 20)
);

create index app_user_profile_image_id_idx on app_user (profile_image_id);

alter table stamp_record
    add constraint stamp_record_user_fk foreign key (user_id) references app_user (id) on delete cascade;
