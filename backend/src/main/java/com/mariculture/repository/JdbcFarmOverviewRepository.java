package com.mariculture.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariculture.model.AlertItem;
import com.mariculture.model.AnalyticsOverview;
import com.mariculture.model.CageSnapshot;
import com.mariculture.model.DeviceAsset;
import com.mariculture.model.DeviceTelemetryRecord;
import com.mariculture.model.FeedingPlan;
import com.mariculture.model.FishRaftLayout;
import com.mariculture.model.FarmingBatch;
import com.mariculture.model.InspectionSubmission;
import com.mariculture.model.MaintenanceWorkOrder;
import com.mariculture.model.MobileTask;
import com.mariculture.model.SalesOrder;
import com.mariculture.model.SpeciesProfile;
import com.mariculture.model.WaterQualityRecord;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Repository
@Profile("sqlite")
public class JdbcFarmOverviewRepository implements FarmOverviewRepository {

    private static final DateTimeFormatter ALERT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String RAFT_LAYOUT_KEY = "RAFT_LAYOUT";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcFarmOverviewRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public int countActiveCages() {
        return queryForInt("select count(*) from cage where status <> ?", "维护");
    }

    @Override
    public int countPendingAlerts() {
        return queryForInt("select count(*) from alert_event where status <> ?", "已处理");
    }

    @Override
    public int countDueTasks() {
        return queryForInt("select count(*) from mobile_task where status <> ?", "已完成");
    }

    @Override
    public List<CageSnapshot> findCages() {
        return jdbcTemplate.query("""
                select code, species_name, status, dissolved_oxygen, ph, stock_count, operation_state
                from cage
                order by code
                """, (rs, rowNum) -> new CageSnapshot(
                rs.getString("code"),
                rs.getString("species_name"),
                rs.getString("status"),
                rs.getString("dissolved_oxygen"),
                rs.getString("ph"),
                rs.getInt("stock_count"),
                rs.getString("operation_state")
        ));
    }

    @Override
    public List<AlertItem> findAlerts() {
        return jdbcTemplate.query("""
                select alert_code, priority, title, status, happened_at
                from alert_event
                order by
                    case priority
                        when '高优先级' then 1
                        when '中优先级' then 2
                        else 3
                    end,
                    id
                """, (rs, rowNum) -> new AlertItem(
                rs.getString("alert_code"),
                rs.getString("priority"),
                rs.getString("title"),
                rs.getString("status"),
                rs.getString("happened_at")
        ));
    }

    @Override
    public List<MobileTask> findMobileTasks() {
        return jdbcTemplate.query("""
                select task_code, title, area, deadline, status
                from mobile_task
                where status <> ?
                order by sort_order, id
                """, (rs, rowNum) -> new MobileTask(
                rs.getString("task_code"),
                rs.getString("title"),
                rs.getString("area"),
                rs.getString("deadline"),
                rs.getString("status")
        ), "已完成");
    }

    @Override
    public List<SpeciesProfile> findSpecies() {
        return jdbcTemplate.query("""
                select code, name, scientific_name, growth_cycle_days, suitable_temperature, suitable_salinity, common_diseases
                from species
                order by name
                """, (rs, rowNum) -> new SpeciesProfile(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("scientific_name"),
                rs.getObject("growth_cycle_days", Integer.class),
                rs.getString("suitable_temperature"),
                rs.getString("suitable_salinity"),
                rs.getString("common_diseases")
        ));
    }

    @Override
    public List<FarmingBatch> findBatches() {
        return jdbcTemplate.query("""
                select batch_code, species_name, cage_code, seeded_on, target_harvest_on, feed_brand, status
                from farming_batch
                order by batch_code
                """, (rs, rowNum) -> new FarmingBatch(
                rs.getString("batch_code"),
                rs.getString("species_name"),
                rs.getString("cage_code"),
                rs.getString("seeded_on"),
                rs.getString("target_harvest_on"),
                rs.getString("feed_brand"),
                rs.getString("status")
        ));
    }

    @Override
    public List<FeedingPlan> findFeedingPlans() {
        return jdbcTemplate.query("""
                select plan_code, batch_code, cage_code, feed_name, recommended_amount, feeding_window, strategy, status
                from feeding_plan
                order by sort_order, id
                """, (rs, rowNum) -> new FeedingPlan(
                rs.getString("plan_code"),
                rs.getString("batch_code"),
                rs.getString("cage_code"),
                rs.getString("feed_name"),
                rs.getString("recommended_amount"),
                rs.getString("feeding_window"),
                rs.getString("strategy"),
                rs.getString("status")
        ));
    }

    @Override
    public List<DeviceAsset> findDevices() {
        return jdbcTemplate.query("""
                select device_code, device_name, device_type, area_name, cage_code, status, last_reading_at, last_maintenance_on, next_maintenance_on
                from device
                order by device_code
                """, (rs, rowNum) -> new DeviceAsset(
                rs.getString("device_code"),
                rs.getString("device_name"),
                rs.getString("device_type"),
                rs.getString("area_name"),
                rs.getString("cage_code"),
                rs.getString("status"),
                rs.getString("last_reading_at"),
                rs.getString("last_maintenance_on"),
                rs.getString("next_maintenance_on")
        ));
    }

    @Override
    public List<DeviceTelemetryRecord> findDeviceTelemetryRecords() {
        return jdbcTemplate.query("""
                select
                    t.record_code,
                    t.device_code,
                    d.device_name,
                    d.device_type,
                    d.cage_code,
                    t.metric_code,
                    t.metric_name,
                    t.metric_value,
                    t.unit,
                    t.risk_level,
                    t.remark,
                    t.recorded_at
                from device_telemetry_record t
                join device d on upper(d.device_code) = upper(t.device_code)
                order by t.recorded_at desc, t.id desc
                limit 20
                """, (rs, rowNum) -> new DeviceTelemetryRecord(
                rs.getString("record_code"),
                rs.getString("device_code"),
                rs.getString("device_name"),
                rs.getString("device_type"),
                rs.getString("cage_code"),
                rs.getString("metric_code"),
                rs.getString("metric_name"),
                rs.getString("metric_value"),
                rs.getString("unit"),
                rs.getString("risk_level"),
                rs.getString("remark"),
                rs.getString("recorded_at")
        ));
    }

    @Override
    public FishRaftLayout findRaftLayout() {
        List<String> rows = jdbcTemplate.query("""
                select layout_json
                from facility_layout
                where layout_key = ?
                """, (rs, rowNum) -> rs.getString("layout_json"), RAFT_LAYOUT_KEY);
        if (rows.isEmpty() || rows.getFirst() == null || rows.getFirst().isBlank()) {
            return null;
        }

        try {
            return objectMapper.readValue(rows.getFirst(), FishRaftLayout.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to read raft layout", exception);
        }
    }

    @Override
    public List<MaintenanceWorkOrder> findMaintenanceOrders() {
        return jdbcTemplate.query("""
                select order_code, device_code, title, priority, assignee, planned_on, status, remark
                from maintenance_order
                order by sort_order, id
                """, (rs, rowNum) -> new MaintenanceWorkOrder(
                rs.getString("order_code"),
                rs.getString("device_code"),
                rs.getString("title"),
                rs.getString("priority"),
                rs.getString("assignee"),
                rs.getString("planned_on"),
                rs.getString("status"),
                rs.getString("remark")
        ));
    }

    @Override
    public List<SalesOrder> findSalesOrders() {
        return jdbcTemplate.query("""
                select order_code, trace_code, batch_code, species_name, customer_name, quantity_kg, total_amount, unit_price, quality_grade, cold_chain_status, status, shipped_on
                from sales_order
                order by shipped_on desc, id desc
                """, (rs, rowNum) -> new SalesOrder(
                rs.getString("order_code"),
                rs.getString("trace_code"),
                rs.getString("batch_code"),
                rs.getString("species_name"),
                rs.getString("customer_name"),
                rs.getBigDecimal("quantity_kg"),
                rs.getBigDecimal("total_amount"),
                rs.getBigDecimal("unit_price"),
                rs.getString("quality_grade"),
                rs.getString("cold_chain_status"),
                rs.getString("status"),
                rs.getString("shipped_on")
        ));
    }

    @Override
    public AnalyticsOverview analyticsOverview() {
        BigDecimal totalSalesAmount = queryForDecimal("select coalesce(sum(total_amount), 0) from sales_order");
        BigDecimal averageUnitPrice = queryForDecimal("""
                select case
                    when coalesce(sum(quantity_kg), 0) = 0 then 0
                    else sum(total_amount) * 1.0 / sum(quantity_kg)
                end
                from sales_order
                """).setScale(1, RoundingMode.HALF_UP);
        BigDecimal grossMarginRate = queryForDecimal("""
                select case
                    when coalesce(sum(total_amount), 0) = 0 then 0
                    else (sum(total_amount) - sum(estimated_cost)) * 100.0 / sum(total_amount)
                end
                from sales_order
                """).setScale(1, RoundingMode.HALF_UP);

        return new AnalyticsOverview(
                totalSalesAmount.setScale(1, RoundingMode.HALF_UP),
                averageUnitPrice,
                grossMarginRate,
                percentage("select count(*) from sales_order where status = '已签收'", "select count(*) from sales_order"),
                percentage("select count(*) from sales_order where trim(trace_code) <> ''", "select count(*) from sales_order"),
                percentage("select count(*) from alert_event where status = '已处理'", "select count(*) from alert_event"),
                percentage("select count(*) from maintenance_order where status = '已完成'", "select count(*) from maintenance_order")
        );
    }

    @Override
    public List<WaterQualityRecord> findWaterQualityRecords() {
        return jdbcTemplate.query("""
                select record_code, cage_code, inspector, water_temperature, dissolved_oxygen, ph, salinity, risk_level, remark, recorded_on
                from water_quality_record
                order by recorded_on desc, id desc
                """, (rs, rowNum) -> new WaterQualityRecord(
                rs.getString("record_code"),
                rs.getString("cage_code"),
                rs.getString("inspector"),
                rs.getString("water_temperature"),
                rs.getString("dissolved_oxygen"),
                rs.getString("ph"),
                rs.getString("salinity"),
                rs.getString("risk_level"),
                rs.getString("remark"),
                LocalDate.parse(rs.getString("recorded_on"))
        ));
    }

    @Override
    public InspectionSubmission saveInspection(InspectionSubmission submission) {
        jdbcTemplate.update("""
                insert into inspection_record (
                    inspector,
                    cage_code,
                    water_temperature,
                    dissolved_oxygen,
                    remark,
                    inspected_on
                ) values (?, ?, ?, ?, ?, ?)
                """,
                submission.inspector(),
                submission.cageCode(),
                submission.waterTemperature(),
                submission.dissolvedOxygen(),
                submission.remark(),
                submission.inspectedOn().toString()
        );
        return submission;
    }

    @Override
    public WaterQualityRecord saveWaterQualityRecord(WaterQualityRecord record) {
        jdbcTemplate.update("""
                insert into water_quality_record (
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
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                record.recordCode(),
                record.cageCode(),
                record.inspector(),
                record.waterTemperature(),
                record.dissolvedOxygen(),
                record.ph(),
                record.salinity(),
                record.riskLevel(),
                record.remark(),
                record.recordedOn().toString()
        );

        jdbcTemplate.update("""
                update cage
                set dissolved_oxygen = ?, ph = ?
                where upper(code) = upper(?)
                """, record.dissolvedOxygen(), record.ph(), record.cageCode());

        return record;
    }

    @Override
    public List<InspectionSubmission> findInspectionHistory() {
        return jdbcTemplate.query("""
                select inspector, cage_code, water_temperature, dissolved_oxygen, remark, inspected_on
                from inspection_record
                order by inspected_on desc, id desc
                """, (rs, rowNum) -> new InspectionSubmission(
                rs.getString("inspector"),
                rs.getString("cage_code"),
                rs.getString("water_temperature"),
                rs.getString("dissolved_oxygen"),
                rs.getString("remark"),
                LocalDate.parse(rs.getString("inspected_on"))
        ));
    }

    @Override
    public CageSnapshot updateCageState(String cageCode, String status, String operationState) {
        int updated = jdbcTemplate.update("""
                update cage
                set status = ?, operation_state = ?
                where upper(code) = upper(?)
                """, status, operationState, cageCode);
        if (updated == 0) {
            return null;
        }
        return findCageByCode(cageCode);
    }

    @Override
    public AlertItem updateAlertStatus(String alertCode, String status) {
        int updated = jdbcTemplate.update("""
                update alert_event
                set status = ?
                where upper(alert_code) = upper(?)
                """, status, alertCode);
        if (updated == 0) {
            return null;
        }
        return findAlertByCode(alertCode);
    }

    @Override
    public MobileTask updateMobileTaskStatus(String taskCode, String status) {
        int updated = jdbcTemplate.update("""
                update mobile_task
                set status = ?
                where upper(task_code) = upper(?)
                """, status, taskCode);
        if (updated == 0) {
            return null;
        }
        return findTaskByCode(taskCode);
    }

    @Override
    public FeedingPlan updateFeedingPlanStatus(String planCode, String status) {
        int updated = jdbcTemplate.update("""
                update feeding_plan
                set status = ?
                where upper(plan_code) = upper(?)
                """, status, planCode);
        if (updated == 0) {
            return null;
        }
        return findFeedingPlanByCode(planCode);
    }

    @Override
    public MaintenanceWorkOrder updateMaintenanceOrderStatus(String orderCode, String status) {
        MaintenanceWorkOrder current = findMaintenanceOrderByCode(orderCode);
        if (current == null) {
            return null;
        }

        jdbcTemplate.update("""
                update maintenance_order
                set status = ?
                where upper(order_code) = upper(?)
                """, status, orderCode);

        if ("待处理".equals(status)) {
            jdbcTemplate.update("""
                    update device
                    set status = ?
                    where upper(device_code) = upper(?)
                    """, "离线", current.deviceCode());
        }

        if ("处理中".equals(status)) {
            jdbcTemplate.update("""
                    update device
                    set status = ?
                    where upper(device_code) = upper(?)
                    """, "检修中", current.deviceCode());
        }

        if ("已完成".equals(status)) {
            LocalDate today = LocalDate.now();
            jdbcTemplate.update("""
                    update device
                    set status = ?, last_maintenance_on = ?, next_maintenance_on = ?
                    where upper(device_code) = upper(?)
                    """, "在线", today.toString(), today.plusDays(30).toString(), current.deviceCode());
        }

        return findMaintenanceOrderByCode(orderCode);
    }

    @Override
    public SalesOrder updateSalesOrderStatus(String orderCode, String status) {
        String coldChainStatus = coldChainStatusFor(status);
        int updated = jdbcTemplate.update("""
                update sales_order
                set status = ?, cold_chain_status = ?
                where upper(order_code) = upper(?)
                """, status, coldChainStatus, orderCode);
        if (updated == 0) {
            return null;
        }
        return findSalesOrderByCode(orderCode);
    }

    @Override
    public DeviceTelemetryRecord saveDeviceTelemetry(DeviceTelemetryRecord record) {
        DeviceAsset current = findDeviceByCode(record.deviceCode());
        if (current == null) {
            return null;
        }

        jdbcTemplate.update("""
                insert into device_telemetry_record (
                    record_code,
                    device_code,
                    metric_code,
                    metric_name,
                    metric_value,
                    unit,
                    risk_level,
                    remark,
                    recorded_at
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                record.recordCode(),
                record.deviceCode(),
                record.metricCode(),
                record.metricName(),
                record.metricValue(),
                record.unit(),
                record.riskLevel(),
                record.remark(),
                record.recordedAt()
        );

        jdbcTemplate.update("""
                update device
                set last_reading_at = ?,
                    status = case
                        when status = '检修中' then status
                        else '在线'
                    end
                where upper(device_code) = upper(?)
                """, record.recordedAt(), record.deviceCode());

        updateCageFromTelemetry(current, record);

        if ("预警".equals(record.riskLevel())) {
            jdbcTemplate.update("""
                    insert into alert_event (
                        alert_code,
                        priority,
                        title,
                        status,
                        happened_at
                    ) values (?, ?, ?, ?, ?)
                    """,
                    alertCodeFor(record),
                    priorityFor(record.metricCode()),
                    alertTitleFor(current, record),
                    "未处理",
                    alertTimeFor(record.recordedAt())
            );
        }

        return findDeviceTelemetryByCode(record.recordCode());
    }

    @Override
    @Transactional
    public FishRaftLayout saveRaftLayout(FishRaftLayout layout) {
        try {
            jdbcTemplate.update("""
                    insert into facility_layout (layout_key, layout_json, updated_at)
                    values (?, ?, ?)
                    on conflict(layout_key) do update set
                        layout_json = excluded.layout_json,
                        updated_at = excluded.updated_at
                    """,
                    RAFT_LAYOUT_KEY,
                    objectMapper.writeValueAsString(layout),
                    layout.updatedAt()
            );
            return layout;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to save raft layout", exception);
        }
    }

    private int queryForInt(String sql, Object... args) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return result == null ? 0 : result;
    }

    private BigDecimal queryForDecimal(String sql, Object... args) {
        BigDecimal result = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return result == null ? BigDecimal.ZERO : result;
    }

    private BigDecimal percentage(String numeratorSql, String denominatorSql) {
        BigDecimal numerator = queryForDecimal(numeratorSql);
        BigDecimal denominator = queryForDecimal(denominatorSql);
        if (denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return numerator.multiply(new BigDecimal("100"))
                .divide(denominator, 1, RoundingMode.HALF_UP);
    }

    private CageSnapshot findCageByCode(String cageCode) {
        List<CageSnapshot> rows = jdbcTemplate.query("""
                select code, species_name, status, dissolved_oxygen, ph, stock_count, operation_state
                from cage
                where upper(code) = upper(?)
                """, (rs, rowNum) -> new CageSnapshot(
                rs.getString("code"),
                rs.getString("species_name"),
                rs.getString("status"),
                rs.getString("dissolved_oxygen"),
                rs.getString("ph"),
                rs.getInt("stock_count"),
                rs.getString("operation_state")
        ), cageCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private AlertItem findAlertByCode(String alertCode) {
        List<AlertItem> rows = jdbcTemplate.query("""
                select alert_code, priority, title, status, happened_at
                from alert_event
                where upper(alert_code) = upper(?)
                """, (rs, rowNum) -> new AlertItem(
                rs.getString("alert_code"),
                rs.getString("priority"),
                rs.getString("title"),
                rs.getString("status"),
                rs.getString("happened_at")
        ), alertCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private MobileTask findTaskByCode(String taskCode) {
        List<MobileTask> rows = jdbcTemplate.query("""
                select task_code, title, area, deadline, status
                from mobile_task
                where upper(task_code) = upper(?)
                """, (rs, rowNum) -> new MobileTask(
                rs.getString("task_code"),
                rs.getString("title"),
                rs.getString("area"),
                rs.getString("deadline"),
                rs.getString("status")
        ), taskCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private FeedingPlan findFeedingPlanByCode(String planCode) {
        List<FeedingPlan> rows = jdbcTemplate.query("""
                select plan_code, batch_code, cage_code, feed_name, recommended_amount, feeding_window, strategy, status
                from feeding_plan
                where upper(plan_code) = upper(?)
                """, (rs, rowNum) -> new FeedingPlan(
                rs.getString("plan_code"),
                rs.getString("batch_code"),
                rs.getString("cage_code"),
                rs.getString("feed_name"),
                rs.getString("recommended_amount"),
                rs.getString("feeding_window"),
                rs.getString("strategy"),
                rs.getString("status")
        ), planCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private MaintenanceWorkOrder findMaintenanceOrderByCode(String orderCode) {
        List<MaintenanceWorkOrder> rows = jdbcTemplate.query("""
                select order_code, device_code, title, priority, assignee, planned_on, status, remark
                from maintenance_order
                where upper(order_code) = upper(?)
                """, (rs, rowNum) -> new MaintenanceWorkOrder(
                rs.getString("order_code"),
                rs.getString("device_code"),
                rs.getString("title"),
                rs.getString("priority"),
                rs.getString("assignee"),
                rs.getString("planned_on"),
                rs.getString("status"),
                rs.getString("remark")
        ), orderCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private DeviceAsset findDeviceByCode(String deviceCode) {
        List<DeviceAsset> rows = jdbcTemplate.query("""
                select device_code, device_name, device_type, area_name, cage_code, status, last_reading_at, last_maintenance_on, next_maintenance_on
                from device
                where upper(device_code) = upper(?)
                """, (rs, rowNum) -> new DeviceAsset(
                rs.getString("device_code"),
                rs.getString("device_name"),
                rs.getString("device_type"),
                rs.getString("area_name"),
                rs.getString("cage_code"),
                rs.getString("status"),
                rs.getString("last_reading_at"),
                rs.getString("last_maintenance_on"),
                rs.getString("next_maintenance_on")
        ), deviceCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private DeviceTelemetryRecord findDeviceTelemetryByCode(String recordCode) {
        List<DeviceTelemetryRecord> rows = jdbcTemplate.query("""
                select
                    t.record_code,
                    t.device_code,
                    d.device_name,
                    d.device_type,
                    d.cage_code,
                    t.metric_code,
                    t.metric_name,
                    t.metric_value,
                    t.unit,
                    t.risk_level,
                    t.remark,
                    t.recorded_at
                from device_telemetry_record t
                join device d on upper(d.device_code) = upper(t.device_code)
                where upper(t.record_code) = upper(?)
                """, (rs, rowNum) -> new DeviceTelemetryRecord(
                rs.getString("record_code"),
                rs.getString("device_code"),
                rs.getString("device_name"),
                rs.getString("device_type"),
                rs.getString("cage_code"),
                rs.getString("metric_code"),
                rs.getString("metric_name"),
                rs.getString("metric_value"),
                rs.getString("unit"),
                rs.getString("risk_level"),
                rs.getString("remark"),
                rs.getString("recorded_at")
        ), recordCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private SalesOrder findSalesOrderByCode(String orderCode) {
        List<SalesOrder> rows = jdbcTemplate.query("""
                select order_code, trace_code, batch_code, species_name, customer_name, quantity_kg, total_amount, unit_price, quality_grade, cold_chain_status, status, shipped_on
                from sales_order
                where upper(order_code) = upper(?)
                """, (rs, rowNum) -> new SalesOrder(
                rs.getString("order_code"),
                rs.getString("trace_code"),
                rs.getString("batch_code"),
                rs.getString("species_name"),
                rs.getString("customer_name"),
                rs.getBigDecimal("quantity_kg"),
                rs.getBigDecimal("total_amount"),
                rs.getBigDecimal("unit_price"),
                rs.getString("quality_grade"),
                rs.getString("cold_chain_status"),
                rs.getString("status"),
                rs.getString("shipped_on")
        ), orderCode);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private String coldChainStatusFor(String status) {
        return switch (status) {
            case "待发货" -> "待出库";
            case "运输中" -> "运输中";
            default -> "已回传";
        };
    }

    private void updateCageFromTelemetry(DeviceAsset device, DeviceTelemetryRecord record) {
        if (device.cageCode() == null || device.cageCode().isBlank()) {
            return;
        }

        if ("DISSOLVED_OXYGEN".equals(record.metricCode())) {
            jdbcTemplate.update("""
                    update cage
                    set dissolved_oxygen = ?,
                        status = case
                            when status = '维护' then status
                            when ? = '预警' then '预警'
                            else status
                        end,
                        operation_state = case
                            when status = '维护' then operation_state
                            when ? = '预警' then '待复检'
                            else operation_state
                        end
                    where upper(code) = upper(?)
                    """, record.metricValue(), record.riskLevel(), record.riskLevel(), device.cageCode());
        }

        if ("PH".equals(record.metricCode())) {
            jdbcTemplate.update("""
                    update cage
                    set ph = ?,
                        status = case
                            when status = '维护' then status
                            when ? = '预警' then '预警'
                            else status
                        end,
                        operation_state = case
                            when status = '维护' then operation_state
                            when ? = '预警' then '待复检'
                            else operation_state
                        end
                    where upper(code) = upper(?)
                    """, record.metricValue(), record.riskLevel(), record.riskLevel(), device.cageCode());
        }
    }

    private String alertCodeFor(DeviceTelemetryRecord record) {
        return "ALERT-" + record.recordCode().replace("DT-", "");
    }

    private String alertTitleFor(DeviceAsset device, DeviceTelemetryRecord record) {
        return switch (record.metricCode()) {
            case "DISSOLVED_OXYGEN" -> "%s %s低于阈值".formatted(device.deviceName(), record.metricName());
            case "PH" -> "%s %s超出适养区间".formatted(device.deviceName(), record.metricName());
            case "SALINITY" -> "%s %s异常波动".formatted(device.deviceName(), record.metricName());
            case "FEED_LEVEL" -> "%s %s低于安全库存".formatted(device.deviceName(), record.metricName());
            case "POWER_LOAD" -> "%s %s异常".formatted(device.deviceName(), record.metricName());
            default -> "%s 遥测异常".formatted(device.deviceName());
        };
    }

    private String priorityFor(String metricCode) {
        return switch (metricCode) {
            case "DISSOLVED_OXYGEN", "POWER_LOAD" -> "高优先级";
            default -> "中优先级";
        };
    }

    private String alertTimeFor(String recordedAt) {
        return LocalDateTime.parse(recordedAt.replace(" ", "T"))
                .format(ALERT_TIME_FORMATTER);
    }
}
