create table if not exists audit_log (
    id integer primary key autoincrement,
    username varchar(64) not null,
    display_name varchar(64) not null,
    role varchar(32) not null,
    action varchar(128) not null,
    request_method varchar(16) not null,
    request_path varchar(255) not null,
    result varchar(16) not null,
    response_status integer not null,
    detail varchar(255) not null default '-',
    happened_at varchar(32) not null
);

create index if not exists idx_audit_log_happened_at on audit_log(happened_at desc);
