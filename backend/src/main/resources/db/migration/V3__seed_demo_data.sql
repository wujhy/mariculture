insert or ignore into species (
    code,
    name,
    scientific_name,
    growth_cycle_days,
    suitable_temperature,
    suitable_salinity
) values
    ('RHV-YELLOW', '大黄鱼', 'Larimichthys crocea', 300, '18-25℃', '24-32ppt'),
    ('POMPANO', '金鲳鱼', 'Trachinotus ovatus', 240, '22-30℃', '18-30ppt'),
    ('GROUPER', '石斑鱼', 'Epinephelus coioides', 330, '24-30℃', '20-34ppt'),
    ('SEABASS', '海鲈鱼', 'Lateolabrax maculatus', 270, '16-28℃', '5-30ppt');

insert or ignore into cage (
    code,
    area_name,
    depth_m,
    status,
    species_name,
    stock_count,
    dissolved_oxygen,
    ph,
    operation_state
) values
    ('CAGE-A01', '东区网箱组', 8.5, '正常', '大黄鱼', 12500, '4.8', '7.9', '巡检完成'),
    ('CAGE-A02', '东区网箱组', 8.0, '预警', '金鲳鱼', 11800, '4.2', '7.4', '待复检'),
    ('CAGE-B03', '深水试验组', 11.0, '正常', '石斑鱼', 9800, '5.1', '8.2', '投喂中'),
    ('CAGE-C07', '西区设备点', 7.6, '维护', '海鲈鱼', 10300, '4.5', '7.8', '设备保养');

insert or ignore into alert_event (
    alert_code,
    priority,
    title,
    status,
    happened_at
) values
    ('ALERT-240501', '高优先级', 'CAGE-A02 溶解氧低于阈值', '未处理', '5 分钟前'),
    ('ALERT-240502', '中优先级', '东区 2 号投喂机剩余料仓不足 20%', '处理中', '18 分钟前'),
    ('ALERT-240503', '中优先级', 'CAGE-C07 巡检保养即将到期', '已处理', '1 小时前');

insert or ignore into mobile_task (
    task_code,
    title,
    area,
    deadline,
    status,
    sort_order
) values
    ('TASK-1001', '晨间水质巡检', '东区网箱组', '09:00 前', '待处理', 10),
    ('TASK-1002', 'CAGE-A02 复检拍照', '东区网箱组', '立即处理', '待处理', 20),
    ('TASK-1003', '增氧机点检', '西区设备点', '今日 15:00', '处理中', 30),
    ('TASK-1004', 'B03 饲料批次复核', '深水试验组', '今日 17:30', '已完成', 40);

insert or ignore into inspection_record (
    inspector,
    cage_code,
    water_temperature,
    dissolved_oxygen,
    remark,
    inspected_on
) values
    ('巡检员-02', 'CAGE-B03', '22.1', '5.1', '上午巡检完成，鱼群活性正常', date('now', '-1 day')),
    ('巡检员-01', 'CAGE-A02', '21.4', '4.2', '已安排复检并检查增氧机', date('now'));

insert or ignore into farming_batch (
    batch_code,
    species_name,
    cage_code,
    seeded_on,
    target_harvest_on,
    feed_brand,
    status
) values
    ('BATCH-2026-001', '大黄鱼', 'CAGE-A01', '2026-02-18', '2026-11-30', '海跃 6 号浮性料', '养殖中'),
    ('BATCH-2026-002', '金鲳鱼', 'CAGE-A02', '2026-01-26', '2026-09-20', '远洋高能膨化料', '养殖中'),
    ('BATCH-2025-017', '石斑鱼', 'CAGE-B03', '2025-11-08', '2026-07-15', '深海优育缓释料', '待出栏');

insert or ignore into feeding_plan (
    plan_code,
    batch_code,
    cage_code,
    feed_name,
    recommended_amount,
    feeding_window,
    strategy,
    status,
    sort_order
) values
    ('FP-260406-01', 'BATCH-2026-001', 'CAGE-A01', '海跃 6 号浮性料', '320kg', '06:30 / 17:30', '低风浪，可按 100% 计划投喂', '待执行', 10),
    ('FP-260406-02', 'BATCH-2026-002', 'CAGE-A02', '远洋高能膨化料', '260kg', '10:00 后复氧复检', '先补氧再减量投喂，控制在 70%', '执行中', 20),
    ('FP-260406-03', 'BATCH-2025-017', 'CAGE-B03', '深海优育缓释料', '180kg', '14:00', '出栏前控料，观察抢食活性', '已执行', 30);
