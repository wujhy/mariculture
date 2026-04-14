alter table cage add column dissolved_oxygen varchar(16);
alter table cage add column ph varchar(16);
alter table cage add column operation_state varchar(64);

create table if not exists mobile_task (
    id integer primary key autoincrement,
    task_code varchar(32) not null unique,
    title varchar(128) not null,
    area varchar(64) not null,
    deadline varchar(32) not null,
    status varchar(16) not null default '待处理',
    sort_order integer not null default 0
);
