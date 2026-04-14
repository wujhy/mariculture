create table if not exists sales_order (
    id integer primary key autoincrement,
    order_code varchar(32) not null unique,
    trace_code varchar(32) not null,
    batch_code varchar(32) not null,
    species_name varchar(64) not null,
    customer_name varchar(128) not null,
    quantity_kg decimal(10,2) not null,
    total_amount decimal(12,2) not null,
    estimated_cost decimal(12,2) not null,
    unit_price decimal(10,2) not null,
    quality_grade varchar(16) not null,
    cold_chain_status varchar(16) not null,
    status varchar(16) not null,
    shipped_on varchar(32) not null
);

insert or ignore into sales_order (
    order_code,
    trace_code,
    batch_code,
    species_name,
    customer_name,
    quantity_kg,
    total_amount,
    estimated_cost,
    unit_price,
    quality_grade,
    cold_chain_status,
    status,
    shipped_on
) values
    ('SO-260406-01', 'TRACE-260406-01', 'BATCH-2025-017', '石斑鱼', '珠海海味供应链', 3200.00, 268800.00, 187000.00, 84.00, 'A 级', '已回传', '已签收', '2026-04-06'),
    ('SO-260405-02', 'TRACE-260405-02', 'BATCH-2026-001', '大黄鱼', '深圳鲜链商贸', 1800.00, 145800.00, 103500.00, 81.00, 'A 级', '运输中', '运输中', '2026-04-05'),
    ('SO-260404-03', 'TRACE-260404-03', 'BATCH-2026-002', '金鲳鱼', '厦门海集市', 1500.00, 108000.00, 79200.00, 72.00, 'B 级', '待出库', '待发货', '2026-04-04');
