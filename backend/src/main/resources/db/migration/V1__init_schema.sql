create table if not exists species (
    id integer primary key autoincrement,
    code varchar(32) not null unique,
    name varchar(64) not null,
    scientific_name varchar(128),
    growth_cycle_days integer,
    suitable_temperature varchar(32),
    suitable_salinity varchar(32),
    created_at varchar(32) not null default CURRENT_TIMESTAMP
);

create table if not exists cage (
    id integer primary key autoincrement,
    code varchar(32) not null unique,
    area_name varchar(64) not null,
    depth_m decimal(6,2),
    status varchar(32) not null,
    species_name varchar(64),
    stock_count integer default 0,
    created_at varchar(32) not null default CURRENT_TIMESTAMP
);

create table if not exists alert_event (
    id integer primary key autoincrement,
    alert_code varchar(32) not null unique,
    priority varchar(16) not null,
    title varchar(255) not null,
    status varchar(16) not null,
    happened_at varchar(32) not null
);

create table if not exists inspection_record (
    id integer primary key autoincrement,
    inspector varchar(64) not null,
    cage_code varchar(32) not null,
    water_temperature varchar(16) not null,
    dissolved_oxygen varchar(16) not null,
    remark varchar(255),
    inspected_on varchar(32) not null
);
