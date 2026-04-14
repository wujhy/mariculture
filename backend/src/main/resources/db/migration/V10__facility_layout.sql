create table if not exists facility_layout (
    layout_key varchar(64) not null primary key,
    layout_json text not null,
    updated_at varchar(32) not null
);
