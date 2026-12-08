create table stamp_category
(
    id          uuid primary key,
    slug        varchar(40)  not null,
    title       varchar(60)  not null,
    description varchar(500) not null,
    position    integer      not null,
    revision    bigint       not null,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    constraint stamp_category_slug_unique unique (slug),
    constraint stamp_category_slug_check check (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    constraint stamp_category_title_check check (length(btrim(title)) > 0)
);

create table stamp
(
    id          uuid primary key,
    category_id uuid          not null,
    name        varchar(60)   not null,
    address     varchar(200)  not null,
    description varchar(1000) not null,
    image_id    uuid,
    latitude    numeric(9, 6),
    longitude   numeric(9, 6),
    qr_code     varchar(22)   not null,
    position    integer       not null,
    is_visible  boolean       not null,
    revision    bigint        not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null,
    constraint stamp_category_fk foreign key (category_id) references stamp_category (id),
    constraint stamp_image_fk foreign key (image_id) references asset (id),
    constraint stamp_qr_code_unique unique (qr_code),
    constraint stamp_qr_code_check check (qr_code ~ '^[0-9A-Za-z]{22}$'),
    constraint stamp_name_check check (length(btrim(name)) > 0),
    constraint stamp_location_check check (
        (latitude is null and longitude is null) or
        (latitude between -90 and 90 and longitude between -180 and 180)
    )
);

create index stamp_category_position_idx on stamp (category_id, position);
create index stamp_image_id_idx on stamp (image_id);

-- user_id gets its foreign key when app_user is created.
create table stamp_record
(
    id           uuid primary key,
    user_id      uuid        not null,
    stamp_id     uuid        not null,
    collected_at timestamptz not null,
    created_at   timestamptz not null,
    updated_at   timestamptz not null,
    constraint stamp_record_stamp_fk foreign key (stamp_id) references stamp (id),
    constraint stamp_record_user_stamp_unique unique (user_id, stamp_id)
);

create index stamp_record_user_collected_idx on stamp_record (user_id, collected_at desc);
create index stamp_record_stamp_id_idx on stamp_record (stamp_id);
