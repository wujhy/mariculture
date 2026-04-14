create table if not exists water_quality_record (
    id integer primary key autoincrement,
    record_code varchar(32) not null unique,
    cage_code varchar(32) not null,
    inspector varchar(64) not null,
    water_temperature varchar(16) not null,
    dissolved_oxygen varchar(16) not null,
    ph varchar(16) not null,
    salinity varchar(16) not null,
    risk_level varchar(16) not null,
    remark varchar(255),
    recorded_on varchar(32) not null
);

insert or ignore into water_quality_record (
    record_code,
    cage_code,
    inspector,
    water_temperature,
    dissolved_oxygen,
    ph,
    salinity,
    risk_level,
    remark,
    recorded_on
) values
    ('WQ-20260406-003', 'CAGE-A02', '巡检员-01', '21.4', '4.2', '7.4', '27.8', '预警', '低氧复检，建议先补氧', date('now')),
    ('WQ-20260405-002', 'CAGE-B03', '巡检员-02', '22.1', '5.1', '8.2', '29.4', '正常', '深水区指标稳定', date('now', '-1 day')),
    ('WQ-20260405-001', 'CAGE-A01', '巡检员-05', '21.7', '4.8', '7.9', '28.1', '正常', '早班采样', date('now', '-1 day'));
