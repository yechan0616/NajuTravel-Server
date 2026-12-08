create table asset
(
    id           uuid primary key,
    storage_key  varchar(100) not null,
    content_type varchar(20)  not null,
    byte_size    bigint       not null,
    width        integer      not null,
    height       integer      not null,
    sha256       bytea        not null,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null,
    constraint asset_storage_key_unique unique (storage_key),
    constraint asset_sha256_unique unique (sha256),
    constraint asset_content_type_check check (content_type in ('image/jpeg', 'image/png', 'image/webp')),
    constraint asset_byte_size_check check (byte_size > 0),
    constraint asset_dimensions_check check (width > 0 and height > 0),
    constraint asset_sha256_length_check check (octet_length(sha256) = 32)
);

create index asset_created_at_idx on asset (created_at);
