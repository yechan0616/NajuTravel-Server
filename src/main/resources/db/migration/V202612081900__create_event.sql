create table event
(
    id          uuid primary key,
    title       varchar(100)  not null,
    description varchar(1000) not null,
    location    varchar(200),
    starts_on   date          not null,
    ends_on     date          not null,
    image_id    uuid,
    is_visible  boolean       not null,
    revision    bigint        not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null,
    constraint event_image_fk foreign key (image_id) references asset (id),
    constraint event_title_check check (length(btrim(title)) > 0),
    constraint event_period_check check (ends_on >= starts_on)
);

create index event_period_idx on event (starts_on, ends_on);
create index event_image_id_idx on event (image_id);
