create table if not exists device_telemetry_record (
    id integer primary key autoincrement,
    record_code varchar(32) not null unique,
    device_code varchar(32) not null,
    metric_code varchar(32) not null,
    metric_name varchar(64) not null,
    metric_value varchar(32) not null,
    unit varchar(16) not null,
    risk_level varchar(16) not null,
    remark varchar(255),
    recorded_at varchar(32) not null
);

insert or ignore into device_telemetry_record (
    record_code,
    device_code,
    metric_code,
    metric_name,
    metric_value,
    unit,
    risk_level,
    remark,
    recorded_at
) values
    ('DT-20260406-001', 'DEV-SENSOR-07', 'DISSOLVED_OXYGEN', '溶解氧', '5.1', 'mg/L', '正常', '深水试验组自动采样', '2026-04-06 08:26'),
    ('DT-20260406-002', 'DEV-AERATOR-02', 'POWER_LOAD', '负载电流', '3.2', 'A', '预警', '增氧机负载偏低，疑似空转', '2026-04-06 07:40'),
    ('DT-20260406-003', 'DEV-FEEDER-01', 'FEED_LEVEL', '料仓余量', '18', '%', '预警', '料仓余量不足，待补料', '2026-04-06 08:15'),
    ('DT-20260406-004', 'DEV-GENSET-01', 'POWER_LOAD', '负载电流', '12.6', 'A', '正常', '备用发电机空载巡检', '2026-04-06 06:50');
