create table if not exists device (
    id integer primary key autoincrement,
    device_code varchar(32) not null unique,
    device_name varchar(64) not null,
    device_type varchar(32) not null,
    area_name varchar(64) not null,
    cage_code varchar(32),
    status varchar(16) not null,
    last_reading_at varchar(32) not null,
    last_maintenance_on varchar(32) not null,
    next_maintenance_on varchar(32) not null
);

create table if not exists maintenance_order (
    id integer primary key autoincrement,
    order_code varchar(32) not null unique,
    device_code varchar(32) not null,
    title varchar(128) not null,
    priority varchar(16) not null,
    assignee varchar(64) not null,
    planned_on varchar(32) not null,
    status varchar(16) not null default '待处理',
    remark varchar(255),
    sort_order integer not null default 0
);

insert or ignore into device (
    device_code,
    device_name,
    device_type,
    area_name,
    cage_code,
    status,
    last_reading_at,
    last_maintenance_on,
    next_maintenance_on
) values
    ('DEV-AERATOR-02', '2 号增氧机', '增氧机', '东区网箱组', 'CAGE-A02', '离线', '2026-04-06 07:40', '2026-03-10', '2026-04-10'),
    ('DEV-FEEDER-01', '1 号自动投喂机', '投喂机', '东区网箱组', 'CAGE-A01', '检修中', '2026-04-06 08:15', '2026-03-28', '2026-04-28'),
    ('DEV-SENSOR-07', '7 号水质传感器', '传感器', '深水试验组', 'CAGE-B03', '在线', '2026-04-06 08:26', '2026-04-01', '2026-05-01'),
    ('DEV-GENSET-01', '西区备用发电机', '发电机', '西区设备点', 'CAGE-C07', '在线', '2026-04-06 06:50', '2026-03-22', '2026-04-22');

insert or ignore into maintenance_order (
    order_code,
    device_code,
    title,
    priority,
    assignee,
    planned_on,
    status,
    remark,
    sort_order
) values
    ('MO-260406-01', 'DEV-AERATOR-02', '增氧机轴承保养', '高优先级', '机修班-林峰', '2026-04-06', '待处理', 'A02 低氧预警后安排停机检查', 10),
    ('MO-260406-02', 'DEV-FEEDER-01', '投喂机料仓校准', '中优先级', '设备管理员-苏杭', '2026-04-06', '处理中', '执行送料机构清理与料位校准', 20),
    ('MO-260407-03', 'DEV-SENSOR-07', '传感器探头清洗', '中优先级', '巡检员-周宁', '2026-04-07', '已完成', '已完成探头清洗与盐度校准', 30);
