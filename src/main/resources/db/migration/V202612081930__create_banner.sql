create table banner
(
    id         uuid primary key,
    title      varchar(60)  not null,
    image_id   uuid         not null,
    link_url   varchar(500),
    position   integer      not null,
    is_visible boolean      not null,
    starts_on  date,
    ends_on    date,
    revision   bigint       not null,
    created_at timestamptz  not null,
    updated_at timestamptz  not null,
    constraint banner_image_fk foreign key (image_id) references asset (id),
    constraint banner_title_check check (length(btrim(title)) > 0),
    constraint banner_link_url_check check (link_url is null or link_url like 'https://%'),
    constraint banner_period_check check (starts_on is null or ends_on is null or ends_on >= starts_on)
);

create index banner_position_idx on banner (position);
create index banner_image_id_idx on banner (image_id);
