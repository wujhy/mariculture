package com.mariculture.service;

import com.mariculture.api.FacilityController;
import com.mariculture.api.MonitoringController;
import com.mariculture.api.OperationsController;
import com.mariculture.api.BadRequestException;
import com.mariculture.api.ResourceNotFoundException;
import com.mariculture.model.AlertItem;
import com.mariculture.model.AnalyticsOverview;
import com.mariculture.model.CageSnapshot;
import com.mariculture.model.DashboardSummary;
import com.mariculture.model.DeviceAsset;
import com.mariculture.model.DeviceTelemetryRecord;
import com.mariculture.model.FeedingPlan;
import com.mariculture.model.FishRaft;
import com.mariculture.model.FishRaftCage;
import com.mariculture.model.FishRaftLayout;
import com.mariculture.model.FarmingBatch;
import com.mariculture.model.InspectionSubmission;
import com.mariculture.model.MaintenanceWorkOrder;
import com.mariculture.model.MobileTask;
import com.mariculture.model.SalesOrder;
import com.mariculture.model.SpeciesProfile;
import com.mariculture.model.WaterQualityRecord;
import com.mariculture.repository.FarmOverviewRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class FarmOverviewService {

    private static final BigDecimal DEFAULT_SURVIVAL_RATE = new BigDecimal("96.8");
    private static final BigDecimal DEFAULT_FEED_CONVERSION_RATE = new BigDecimal("1.34");
    private static final String DEFAULT_FARM_NAME = "东澳外海基地";
    private static final DateTimeFormatter WATER_QUALITY_CODE_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter DEVICE_TELEMETRY_CODE_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter LAYOUT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final AtomicInteger WATER_QUALITY_SEQUENCE = new AtomicInteger(10);
    private static final AtomicInteger DEVICE_TELEMETRY_SEQUENCE = new AtomicInteger(4);

    private final FarmOverviewRepository repository;
    private final List<CageSnapshot> cageSnapshots = new CopyOnWriteArrayList<>(List.of(
            new CageSnapshot("CAGE-A01", "大黄鱼", "正常", "4.8", "7.9", 12500, "巡检完成"),
            new CageSnapshot("CAGE-A02", "金鲳鱼", "预警", "4.2", "7.4", 11800, "待复检"),
            new CageSnapshot("CAGE-B03", "石斑鱼", "正常", "5.1", "8.2", 9800, "投喂中"),
            new CageSnapshot("CAGE-C07", "海鲈鱼", "维护", "4.5", "7.8", 10300, "设备保养")
    ));
    private final List<AlertItem> alertItems = new CopyOnWriteArrayList<>(List.of(
            new AlertItem("ALERT-240501", "高优先级", "CAGE-A02 溶解氧低于阈值", "未处理", "5 分钟前"),
            new AlertItem("ALERT-240502", "中优先级", "东区 2 号投喂机剩余料仓不足 20%", "处理中", "18 分钟前"),
            new AlertItem("ALERT-240503", "中优先级", "CAGE-C07 巡检保养即将到期", "已处理", "1 小时前")
    ));
    private final List<MobileTask> taskItems = new CopyOnWriteArrayList<>(List.of(
            new MobileTask("TASK-1001", "晨间水质巡检", "东区网箱组", "09:00 前", "待处理"),
            new MobileTask("TASK-1002", "CAGE-A02 复检拍照", "东区网箱组", "立即处理", "待处理"),
            new MobileTask("TASK-1003", "增氧机点检", "西区设备点", "今日 15:00", "处理中")
    ));
    private final List<SpeciesProfile> speciesProfiles = new CopyOnWriteArrayList<>(List.of(
            new SpeciesProfile("RHV-YELLOW", "大黄鱼", "Larimichthys crocea", 300, "18-25℃", "24-32ppt", "刺激隐核虫、弧菌性肠炎"),
            new SpeciesProfile("POMPANO", "金鲳鱼", "Trachinotus ovatus", 240, "22-30℃", "18-30ppt", "链球菌病、鳃部寄生虫"),
            new SpeciesProfile("GROUPER", "石斑鱼", "Epinephelus coioides", 330, "24-30℃", "20-34ppt", "虹彩病毒、诺卡氏菌病"),
            new SpeciesProfile("SEABASS", "海鲈鱼", "Lateolabrax maculatus", 270, "16-28℃", "5-30ppt", "弧菌病、烂鳃病")
    ));
    private final List<FarmingBatch> batchItems = new CopyOnWriteArrayList<>(List.of(
            new FarmingBatch("BATCH-2025-017", "石斑鱼", "CAGE-B03", "2025-11-08", "2026-07-15", "深海优育缓释料", "待出栏"),
            new FarmingBatch("BATCH-2026-001", "大黄鱼", "CAGE-A01", "2026-02-18", "2026-11-30", "海跃 6 号浮性料", "养殖中"),
            new FarmingBatch("BATCH-2026-002", "金鲳鱼", "CAGE-A02", "2026-01-26", "2026-09-20", "远洋高能膨化料", "养殖中")
    ));
    private final List<FeedingPlan> feedingPlans = new CopyOnWriteArrayList<>(List.of(
            new FeedingPlan("FP-260406-01", "BATCH-2026-001", "CAGE-A01", "海跃 6 号浮性料", "320kg", "06:30 / 17:30", "低风浪，可按 100% 计划投喂", "待执行"),
            new FeedingPlan("FP-260406-02", "BATCH-2026-002", "CAGE-A02", "远洋高能膨化料", "260kg", "10:00 后复氧复检", "先补氧再减量投喂，控制在 70%", "执行中"),
            new FeedingPlan("FP-260406-03", "BATCH-2025-017", "CAGE-B03", "深海优育缓释料", "180kg", "14:00", "出栏前控料，观察抢食活性", "已执行")
    ));
    private final List<DeviceAsset> devices = new CopyOnWriteArrayList<>(List.of(
            new DeviceAsset("DEV-AERATOR-02", "2 号增氧机", "增氧机", "东区网箱组", "CAGE-A02", "离线", "2026-04-06 07:40", "2026-03-10", "2026-04-10"),
            new DeviceAsset("DEV-FEEDER-01", "1 号自动投喂机", "投喂机", "东区网箱组", "CAGE-A01", "检修中", "2026-04-06 08:15", "2026-03-28", "2026-04-28"),
            new DeviceAsset("DEV-SENSOR-07", "7 号水质传感器", "传感器", "深水试验组", "CAGE-B03", "在线", "2026-04-06 08:26", "2026-04-01", "2026-05-01"),
            new DeviceAsset("DEV-GENSET-01", "西区备用发电机", "发电机", "西区设备点", "CAGE-C07", "在线", "2026-04-06 06:50", "2026-03-22", "2026-04-22")
    ));
    private final List<MaintenanceWorkOrder> maintenanceOrders = new CopyOnWriteArrayList<>(List.of(
            new MaintenanceWorkOrder("MO-260406-01", "DEV-AERATOR-02", "增氧机轴承保养", "高优先级", "机修班-林峰", "2026-04-06", "待处理", "A02 低氧预警后安排停机检查"),
            new MaintenanceWorkOrder("MO-260406-02", "DEV-FEEDER-01", "投喂机料仓校准", "中优先级", "设备管理员-苏杭", "2026-04-06", "处理中", "执行送料机构清理与料位校准"),
            new MaintenanceWorkOrder("MO-260407-03", "DEV-SENSOR-07", "传感器探头清洗", "中优先级", "巡检员-周宁", "2026-04-07", "已完成", "已完成探头清洗与盐度校准")
    ));
    private final List<DeviceTelemetryRecord> deviceTelemetryRecords = new CopyOnWriteArrayList<>(List.of(
            new DeviceTelemetryRecord("DT-20260406-001", "DEV-SENSOR-07", "7 号水质传感器", "传感器", "CAGE-B03", "DISSOLVED_OXYGEN", "溶解氧", "5.1", "mg/L", "正常", "深水试验组自动采样", "2026-04-06 08:26"),
            new DeviceTelemetryRecord("DT-20260406-002", "DEV-AERATOR-02", "2 号增氧机", "增氧机", "CAGE-A02", "POWER_LOAD", "负载电流", "3.2", "A", "预警", "增氧机负载偏低，疑似空转", "2026-04-06 07:40"),
            new DeviceTelemetryRecord("DT-20260406-003", "DEV-FEEDER-01", "1 号自动投喂机", "投喂机", "CAGE-A01", "FEED_LEVEL", "料仓余量", "18", "%", "预警", "料仓余量不足，待补料", "2026-04-06 08:15"),
            new DeviceTelemetryRecord("DT-20260406-004", "DEV-GENSET-01", "西区备用发电机", "发电机", "CAGE-C07", "POWER_LOAD", "负载电流", "12.6", "A", "正常", "备用发电机空载巡检", "2026-04-06 06:50")
    ));
    private final List<SalesOrder> salesOrders = new CopyOnWriteArrayList<>(List.of(
            new SalesOrder("SO-260406-01", "TRACE-260406-01", "BATCH-2025-017", "石斑鱼", "珠海海味供应链", new BigDecimal("3200.00"), new BigDecimal("268800.00"), new BigDecimal("84.00"), "A 级", "已回传", "已签收", "2026-04-06"),
            new SalesOrder("SO-260405-02", "TRACE-260405-02", "BATCH-2026-001", "大黄鱼", "深圳鲜链商贸", new BigDecimal("1800.00"), new BigDecimal("145800.00"), new BigDecimal("81.00"), "A 级", "运输中", "运输中", "2026-04-05"),
            new SalesOrder("SO-260404-03", "TRACE-260404-03", "BATCH-2026-002", "金鲳鱼", "厦门海集市", new BigDecimal("1500.00"), new BigDecimal("108000.00"), new BigDecimal("72.00"), "B 级", "待出库", "待发货", "2026-04-04")
    ));
    private final List<InspectionSubmission> inspections = new CopyOnWriteArrayList<>(List.of(
            new InspectionSubmission("巡检员-02", "CAGE-B03", "22.1", "5.1", "上午巡检完成，鱼群活性正常", LocalDate.now().minusDays(1)),
            new InspectionSubmission("巡检员-01", "CAGE-A02", "21.4", "4.2", "已安排复检并检查增氧机", LocalDate.now())
    ));
    private final List<WaterQualityRecord> waterQualityRecords = new CopyOnWriteArrayList<>(List.of(
            new WaterQualityRecord("WQ-20260406-003", "CAGE-A02", "巡检员-01", "21.4", "4.2", "7.4", "27.8", "预警", "低氧复检，建议先补氧", LocalDate.now()),
            new WaterQualityRecord("WQ-20260405-002", "CAGE-B03", "巡检员-02", "22.1", "5.1", "8.2", "29.4", "正常", "深水区指标稳定", LocalDate.now().minusDays(1)),
            new WaterQualityRecord("WQ-20260405-001", "CAGE-A01", "巡检员-05", "21.7", "4.8", "7.9", "28.1", "正常", "早班采样", LocalDate.now().minusDays(1))
    ));

    private volatile FishRaftLayout raftLayout;

    private final AppDictionaryService dictionaryService;

    public FarmOverviewService(ObjectProvider<FarmOverviewRepository> repositoryProvider, AppDictionaryService dictionaryService) {
        this.repository = repositoryProvider.getIfAvailable();
        this.dictionaryService = dictionaryService;
        this.raftLayout = buildDefaultRaftLayout(cageSnapshots);
    }

    @Cacheable("dashboardSummary")
    public DashboardSummary dashboardSummary() {
        if (!persistenceEnabled()) {
            return new DashboardSummary(
                    (int) cageSnapshots.stream().filter(cage -> !"维护".equals(cage.status())).count(),
                    (int) alertItems.stream().filter(alert -> !"已处理".equals(alert.status())).count(),
                    DEFAULT_SURVIVAL_RATE,
                    DEFAULT_FEED_CONVERSION_RATE,
                    (int) taskItems.stream().filter(task -> !"已完成".equals(task.status())).count(),
                    DEFAULT_FARM_NAME
            );
        }

        return new DashboardSummary(
                repository.countActiveCages(),
                repository.countPendingAlerts(),
                DEFAULT_SURVIVAL_RATE,
                DEFAULT_FEED_CONVERSION_RATE,
                repository.countDueTasks(),
                DEFAULT_FARM_NAME
        );
    }

    public List<CageSnapshot> cages() {
        if (!persistenceEnabled()) {
            return List.copyOf(cageSnapshots);
        }

        return repository.findCages();
    }

    public FishRaftLayout raftLayout() {
        List<CageSnapshot> allCages = cages();
        if (!persistenceEnabled()) {
            return mergeRaftLayoutWithCages(raftLayout, allCages);
        }

        FishRaftLayout stored = repository.findRaftLayout();
        if (stored == null || stored.rafts() == null) {
            return buildDefaultRaftLayout(allCages);
        }
        return mergeRaftLayoutWithCages(stored, allCages);
    }

    public FishRaftLayout saveRaftLayout(FishRaftLayout nextLayout) {
        List<CageSnapshot> allCages = cages();
        FishRaftLayout normalized = normalizeRaftLayout(nextLayout, allCages);
        if (!persistenceEnabled()) {
            raftLayout = normalized;
            return mergeRaftLayoutWithCages(normalized, allCages);
        }

        FishRaftLayout saved = repository.saveRaftLayout(normalized);
        return mergeRaftLayoutWithCages(saved, allCages);
    }

    public List<AlertItem> alerts() {
        if (!persistenceEnabled()) {
            return List.copyOf(alertItems);
        }

        return repository.findAlerts();
    }

    public List<MobileTask> mobileTasks() {
        if (!persistenceEnabled()) {
            return taskItems.stream()
                    .filter(task -> !"已完成".equals(task.status()))
                    .toList();
        }

        return repository.findMobileTasks();
    }

    public List<SpeciesProfile> species() {
        if (!persistenceEnabled()) {
            return List.copyOf(speciesProfiles);
        }

        return repository.findSpecies();
    }

    public List<FarmingBatch> batches() {
        if (!persistenceEnabled()) {
            return List.copyOf(batchItems);
        }

        return repository.findBatches();
    }

    public List<FeedingPlan> feedingPlans() {
        if (!persistenceEnabled()) {
            return List.copyOf(feedingPlans);
        }

        return repository.findFeedingPlans();
    }

    public List<DeviceAsset> devices() {
        if (!persistenceEnabled()) {
            return List.copyOf(devices);
        }

        return repository.findDevices();
    }

    public List<MaintenanceWorkOrder> maintenanceOrders() {
        if (!persistenceEnabled()) {
            return List.copyOf(maintenanceOrders);
        }

        return repository.findMaintenanceOrders();
    }

    public List<DeviceTelemetryRecord> deviceTelemetryRecords() {
        if (!persistenceEnabled()) {
            return List.copyOf(deviceTelemetryRecords);
        }

        return repository.findDeviceTelemetryRecords();
    }

    public List<SalesOrder> salesOrders() {
        if (!persistenceEnabled()) {
            return List.copyOf(salesOrders);
        }

        return repository.findSalesOrders();
    }

    public AnalyticsOverview analyticsOverview() {
        if (persistenceEnabled()) {
            return repository.analyticsOverview();
        }

        BigDecimal totalSalesAmount = salesOrders.stream()
                .map(SalesOrder::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalQuantity = salesOrders.stream()
                .map(SalesOrder::quantityKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averageUnitPrice = totalQuantity.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : totalSalesAmount.divide(totalQuantity, 1, RoundingMode.HALF_UP);
        BigDecimal grossMarginRate = totalSalesAmount.subtract(new BigDecimal("369700.00"))
                .multiply(new BigDecimal("100"))
                .divide(totalSalesAmount, 1, RoundingMode.HALF_UP);

        return new AnalyticsOverview(
                totalSalesAmount.setScale(1, RoundingMode.HALF_UP),
                averageUnitPrice,
                grossMarginRate,
                rate(salesOrders.stream().filter(order -> "已签收".equals(order.status())).count(), salesOrders.size()),
                rate(salesOrders.stream().filter(order -> order.traceCode() != null && !order.traceCode().isBlank()).count(), salesOrders.size()),
                rate(alertItems.stream().filter(alert -> "已处理".equals(alert.status())).count(), alertItems.size()),
                rate(maintenanceOrders.stream().filter(order -> "已完成".equals(order.status())).count(), maintenanceOrders.size())
        );
    }

    public InspectionSubmission submitInspection(OperationsController.InspectionRequest request) {
        InspectionSubmission submission = normalizeInspection(request);
        if (persistenceEnabled()) {
            return repository.saveInspection(submission);
        }

        inspections.add(0, submission);
        return submission;
    }

    public List<InspectionSubmission> inspectionHistory() {
        if (!persistenceEnabled()) {
            return List.copyOf(inspections);
        }

        return repository.findInspectionHistory();
    }

    public List<WaterQualityRecord> waterQualityRecords() {
        if (!persistenceEnabled()) {
            return List.copyOf(waterQualityRecords);
        }

        return repository.findWaterQualityRecords();
    }

    public WaterQualityRecord submitWaterQualityRecord(MonitoringController.WaterQualityRecordRequest request) {
        WaterQualityRecord record = normalizeWaterQualityRecord(request);
        if (persistenceEnabled()) {
            WaterQualityRecord saved = repository.saveWaterQualityRecord(record);
            refreshCageSnapshot(saved);
            return saved;
        }

        waterQualityRecords.add(0, record);
        refreshCageSnapshot(record);
        return record;
    }

    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public DeviceTelemetryRecord submitDeviceTelemetry(FacilityController.DeviceTelemetryRequest request, String deviceCode) {
        DeviceTelemetryRecord record = normalizeDeviceTelemetryRecord(request, deviceCode);
        if (persistenceEnabled()) {
            DeviceTelemetryRecord saved = repository.saveDeviceTelemetry(record);
            if (saved == null) {
                throw new ResourceNotFoundException("未找到设备: " + normalizeCode(deviceCode));
            }
            refreshDeviceSnapshot(saved);
            if ("预警".equals(saved.riskLevel())) {
                createOrUpdateMemoryAlert(saved);
            }
            return saved;
        }

        refreshDeviceSnapshot(record);
        if ("预警".equals(record.riskLevel())) {
            createOrUpdateMemoryAlert(record);
        }
        refreshCageSnapshot(record);
        deviceTelemetryRecords.add(0, record);
        return record;
    }

    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public CageSnapshot updateCageState(String cageCode, String status, String operationState) {
        String normalizedCode = normalizeCode(cageCode);
        String normalizedStatus = requireDictionaryCode("cage_status", status, "网箱状态不正确");
        String normalizedOperationState = operationState.trim();

        if (persistenceEnabled()) {
            CageSnapshot updated = repository.updateCageState(normalizedCode, normalizedStatus, normalizedOperationState);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到网箱: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < cageSnapshots.size(); index++) {
            CageSnapshot current = cageSnapshots.get(index);
            if (current.cageCode().equalsIgnoreCase(normalizedCode)) {
                CageSnapshot updated = new CageSnapshot(
                        current.cageCode(),
                        current.speciesName(),
                        normalizedStatus,
                        current.dissolvedOxygen(),
                        current.ph(),
                        current.stockCount(),
                        normalizedOperationState
                );
                cageSnapshots.set(index, updated);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到网箱: " + normalizedCode);
    }

    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public AlertItem updateAlertStatus(String alertCode, String status) {
        String normalizedCode = normalizeCode(alertCode);
        String normalizedStatus = requireDictionaryCode("alert_status", status, "告警状态不正确");

        if (persistenceEnabled()) {
            AlertItem updated = repository.updateAlertStatus(normalizedCode, normalizedStatus);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到告警: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < alertItems.size(); index++) {
            AlertItem current = alertItems.get(index);
            if (current.alertCode().equalsIgnoreCase(normalizedCode)) {
                AlertItem updated = new AlertItem(
                        current.alertCode(),
                        current.priority(),
                        current.title(),
                        normalizedStatus,
                        current.happenedAt()
                );
                alertItems.set(index, updated);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到告警: " + normalizedCode);
    }

    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public MobileTask updateMobileTaskStatus(String taskCode, String status) {
        String normalizedCode = normalizeCode(taskCode);
        String normalizedStatus = requireDictionaryCode("task_status", status, "任务状态不正确");

        if (persistenceEnabled()) {
            MobileTask updated = repository.updateMobileTaskStatus(normalizedCode, normalizedStatus);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到任务: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < taskItems.size(); index++) {
            MobileTask current = taskItems.get(index);
            if (current.taskCode().equalsIgnoreCase(normalizedCode)) {
                MobileTask updated = new MobileTask(
                        current.taskCode(),
                        current.title(),
                        current.area(),
                        current.deadline(),
                        normalizedStatus
                );
                taskItems.set(index, updated);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到任务: " + normalizedCode);
    }

    public FeedingPlan updateFeedingPlanStatus(String planCode, String status) {
        String normalizedCode = normalizeCode(planCode);
        String normalizedStatus = requireDictionaryCode("feeding_status", status, "投喂计划状态不正确");

        if (persistenceEnabled()) {
            FeedingPlan updated = repository.updateFeedingPlanStatus(normalizedCode, normalizedStatus);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到投喂计划: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < feedingPlans.size(); index++) {
            FeedingPlan current = feedingPlans.get(index);
            if (current.planCode().equalsIgnoreCase(normalizedCode)) {
                FeedingPlan updated = new FeedingPlan(
                        current.planCode(),
                        current.batchCode(),
                        current.cageCode(),
                        current.feedName(),
                        current.recommendedAmount(),
                        current.feedingWindow(),
                        current.strategy(),
                        normalizedStatus
                );
                feedingPlans.set(index, updated);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到投喂计划: " + normalizedCode);
    }

    public MaintenanceWorkOrder updateMaintenanceOrderStatus(String orderCode, String status) {
        String normalizedCode = normalizeCode(orderCode);
        String normalizedStatus = requireDictionaryCode("maintenance_status", status, "工单状态不正确");

        if (persistenceEnabled()) {
            MaintenanceWorkOrder updated = repository.updateMaintenanceOrderStatus(normalizedCode, normalizedStatus);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到保养工单: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < maintenanceOrders.size(); index++) {
            MaintenanceWorkOrder current = maintenanceOrders.get(index);
            if (current.orderCode().equalsIgnoreCase(normalizedCode)) {
                MaintenanceWorkOrder updated = new MaintenanceWorkOrder(
                        current.orderCode(),
                        current.deviceCode(),
                        current.title(),
                        current.priority(),
                        current.assignee(),
                        current.plannedOn(),
                        normalizedStatus,
                        current.remark()
                );
                maintenanceOrders.set(index, updated);
                syncDeviceForMaintenanceOrder(current.deviceCode(), normalizedStatus);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到保养工单: " + normalizedCode);
    }

    public SalesOrder updateSalesOrderStatus(String orderCode, String status) {
        String normalizedCode = normalizeCode(orderCode);
        String normalizedStatus = requireDictionaryCode("sales_order_status", status, "订单状态不正确");

        if (persistenceEnabled()) {
            SalesOrder updated = repository.updateSalesOrderStatus(normalizedCode, normalizedStatus);
            if (updated == null) {
                throw new ResourceNotFoundException("未找到销售订单: " + normalizedCode);
            }
            return updated;
        }

        for (int index = 0; index < salesOrders.size(); index++) {
            SalesOrder current = salesOrders.get(index);
            if (current.orderCode().equalsIgnoreCase(normalizedCode)) {
                SalesOrder updated = new SalesOrder(
                        current.orderCode(),
                        current.traceCode(),
                        current.batchCode(),
                        current.speciesName(),
                        current.customerName(),
                        current.quantityKg(),
                        current.totalAmount(),
                        current.unitPrice(),
                        current.qualityGrade(),
                        coldChainStatusFor(normalizedStatus),
                        normalizedStatus,
                        current.shippedOn()
                );
                salesOrders.set(index, updated);
                return updated;
            }
        }

        throw new ResourceNotFoundException("未找到销售订单: " + normalizedCode);
    }

    private boolean persistenceEnabled() {
        return repository != null;
    }

    private InspectionSubmission normalizeInspection(OperationsController.InspectionRequest request) {
        return new InspectionSubmission(
                request.inspector().trim(),
                normalizeCode(request.cageCode()),
                request.waterTemperature().trim(),
                request.dissolvedOxygen().trim(),
                request.remark() == null ? "" : request.remark().trim(),
                request.inspectedOn() == null ? LocalDate.now() : request.inspectedOn()
        );
    }

    private WaterQualityRecord normalizeWaterQualityRecord(MonitoringController.WaterQualityRecordRequest request) {
        LocalDate recordedOn = request.recordedOn() == null ? LocalDate.now() : request.recordedOn();
        return new WaterQualityRecord(
                nextWaterQualityCode(recordedOn),
                normalizeCode(request.cageCode()),
                request.inspector().trim(),
                request.waterTemperature().trim(),
                request.dissolvedOxygen().trim(),
                request.ph().trim(),
                request.salinity().trim(),
                evaluateRiskLevel(request.dissolvedOxygen(), request.ph(), request.salinity()),
                request.remark() == null ? "" : request.remark().trim(),
                recordedOn
        );
    }

    private DeviceTelemetryRecord normalizeDeviceTelemetryRecord(FacilityController.DeviceTelemetryRequest request, String deviceCode) {
        DeviceAsset device = findDeviceSnapshot(normalizeCode(deviceCode));
        if (device == null) {
            throw new ResourceNotFoundException("未找到设备: " + normalizeCode(deviceCode));
        }

        String metricCode = requireDictionaryCode("telemetry_metric", request.metricCode(), "指标类型不正确");
        LocalDateTime recordedAt = request.recordedAt() == null ? LocalDateTime.now() : request.recordedAt();
        return new DeviceTelemetryRecord(
                nextDeviceTelemetryCode(recordedAt.toLocalDate()),
                device.deviceCode(),
                device.deviceName(),
                device.deviceType(),
                device.cageCode(),
                metricCode,
                metricNameFor(metricCode),
                request.metricValue().trim(),
                unitFor(metricCode),
                evaluateDeviceRiskLevel(metricCode, request.metricValue()),
                request.remark() == null ? "" : request.remark().trim(),
                recordedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        );
    }

    private void refreshCageSnapshot(WaterQualityRecord record) {
        for (int index = 0; index < cageSnapshots.size(); index++) {
            CageSnapshot current = cageSnapshots.get(index);
            if (current.cageCode().equalsIgnoreCase(record.cageCode())) {
                String nextStatus = current.status();
                String nextOperationState = current.operationState();
                if (!"维护".equals(current.status())) {
                    nextStatus = "预警".equals(record.riskLevel()) ? "预警" : "正常";
                    nextOperationState = "预警".equals(record.riskLevel()) ? "待复检" : current.operationState();
                }
                cageSnapshots.set(index, new CageSnapshot(
                        current.cageCode(),
                        current.speciesName(),
                        nextStatus,
                        record.dissolvedOxygen(),
                        record.ph(),
                        current.stockCount(),
                        nextOperationState
                ));
                return;
            }
        }
    }

    private void refreshCageSnapshot(DeviceTelemetryRecord record) {
        if (record.cageCode() == null || record.cageCode().isBlank()) {
            return;
        }

        for (int index = 0; index < cageSnapshots.size(); index++) {
            CageSnapshot current = cageSnapshots.get(index);
            if (current.cageCode().equalsIgnoreCase(record.cageCode())) {
                String dissolvedOxygen = current.dissolvedOxygen();
                String ph = current.ph();
                if ("DISSOLVED_OXYGEN".equals(record.metricCode())) {
                    dissolvedOxygen = record.metricValue();
                }
                if ("PH".equals(record.metricCode())) {
                    ph = record.metricValue();
                }

                String nextStatus = current.status();
                String nextOperationState = current.operationState();
                if (!"维护".equals(current.status()) && "预警".equals(record.riskLevel())) {
                    nextStatus = "预警";
                    nextOperationState = "待复检";
                }

                cageSnapshots.set(index, new CageSnapshot(
                        current.cageCode(),
                        current.speciesName(),
                        nextStatus,
                        dissolvedOxygen,
                        ph,
                        current.stockCount(),
                        nextOperationState
                ));
                return;
            }
        }
    }

    private String nextWaterQualityCode(LocalDate recordedOn) {
        return "WQ-" + recordedOn.format(WATER_QUALITY_CODE_DATE) + "-" + String.format("%03d", WATER_QUALITY_SEQUENCE.incrementAndGet());
    }

    private String nextDeviceTelemetryCode(LocalDate recordedOn) {
        return "DT-" + recordedOn.format(DEVICE_TELEMETRY_CODE_DATE) + "-" + String.format("%03d", DEVICE_TELEMETRY_SEQUENCE.incrementAndGet());
    }

    private void refreshDeviceSnapshot(DeviceTelemetryRecord record) {
        for (int index = 0; index < devices.size(); index++) {
            DeviceAsset current = devices.get(index);
            if (current.deviceCode().equalsIgnoreCase(record.deviceCode())) {
                String nextStatus = "检修中".equals(current.status()) ? current.status() : "在线";
                devices.set(index, new DeviceAsset(
                        current.deviceCode(),
                        current.deviceName(),
                        current.deviceType(),
                        current.areaName(),
                        current.cageCode(),
                        nextStatus,
                        record.recordedAt(),
                        current.lastMaintenanceOn(),
                        current.nextMaintenanceOn()
                ));
                return;
            }
        }
    }

    private void createOrUpdateMemoryAlert(DeviceTelemetryRecord record) {
        AlertItem alert = new AlertItem(
                "ALERT-" + record.recordCode().replace("DT-", ""),
                telemetryPriority(record.metricCode()),
                telemetryAlertTitle(record),
                "未处理",
                record.recordedAt()
        );
        alertItems.removeIf(item -> item.alertCode().equalsIgnoreCase(alert.alertCode()));
        alertItems.add(0, alert);
    }

    private void syncDeviceForMaintenanceOrder(String deviceCode, String orderStatus) {
        for (int index = 0; index < devices.size(); index++) {
            DeviceAsset current = devices.get(index);
            if (current.deviceCode().equalsIgnoreCase(deviceCode)) {
                String nextStatus = current.status();
                String lastMaintenanceOn = current.lastMaintenanceOn();
                String nextMaintenanceOn = current.nextMaintenanceOn();

                if ("待处理".equals(orderStatus)) {
                    nextStatus = "离线";
                }
                if ("处理中".equals(orderStatus)) {
                    nextStatus = "检修中";
                }
                if ("已完成".equals(orderStatus)) {
                    LocalDate today = LocalDate.now();
                    nextStatus = "在线";
                    lastMaintenanceOn = today.toString();
                    nextMaintenanceOn = today.plusDays(30).toString();
                }

                devices.set(index, new DeviceAsset(
                        current.deviceCode(),
                        current.deviceName(),
                        current.deviceType(),
                        current.areaName(),
                        current.cageCode(),
                        nextStatus,
                        current.lastReadingAt(),
                        lastMaintenanceOn,
                        nextMaintenanceOn
                ));
                return;
            }
        }
    }

    private DeviceAsset findDeviceSnapshot(String deviceCode) {
        List<DeviceAsset> allDevices = persistenceEnabled() ? repository.findDevices() : devices;
        return allDevices.stream()
                .filter(item -> item.deviceCode().equalsIgnoreCase(deviceCode))
                .findFirst()
                .orElse(null);
    }

    private BigDecimal rate(long numerator, int denominator) {
        if (denominator == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(numerator)
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }

    private String coldChainStatusFor(String status) {
        return switch (status) {
            case "待发货" -> "待出库";
            case "运输中" -> "运输中";
            default -> "已回传";
        };
    }

    private String evaluateDeviceRiskLevel(String metricCode, String metricValue) {
        BigDecimal value = new BigDecimal(metricValue.trim());
        return switch (metricCode) {
            case "DISSOLVED_OXYGEN" -> value.compareTo(new BigDecimal("4.5")) < 0 ? "预警" : "正常";
            case "PH" -> value.compareTo(new BigDecimal("7.6")) < 0 || value.compareTo(new BigDecimal("8.4")) > 0 ? "预警" : "正常";
            case "SALINITY" -> value.compareTo(new BigDecimal("20")) < 0 || value.compareTo(new BigDecimal("32")) > 0 ? "预警" : "正常";
            case "FEED_LEVEL" -> value.compareTo(new BigDecimal("20")) < 0 ? "预警" : "正常";
            case "POWER_LOAD" -> value.compareTo(new BigDecimal("5")) < 0 || value.compareTo(new BigDecimal("25")) > 0 ? "预警" : "正常";
            default -> "正常";
        };
    }

    private String metricNameFor(String metricCode) {
        return switch (metricCode) {
            case "DISSOLVED_OXYGEN" -> "溶解氧";
            case "PH" -> "pH";
            case "SALINITY" -> "盐度";
            case "FEED_LEVEL" -> "料仓余量";
            case "POWER_LOAD" -> "负载电流";
            default -> metricCode;
        };
    }

    private String unitFor(String metricCode) {
        return switch (metricCode) {
            case "DISSOLVED_OXYGEN" -> "mg/L";
            case "PH" -> "";
            case "SALINITY" -> "ppt";
            case "FEED_LEVEL" -> "%";
            case "POWER_LOAD" -> "A";
            default -> "";
        };
    }

    private String telemetryPriority(String metricCode) {
        return switch (metricCode) {
            case "DISSOLVED_OXYGEN", "POWER_LOAD" -> "高优先级";
            default -> "中优先级";
        };
    }

    private String telemetryAlertTitle(DeviceTelemetryRecord record) {
        return switch (record.metricCode()) {
            case "DISSOLVED_OXYGEN" -> record.deviceName() + " 溶解氧低于阈值";
            case "PH" -> record.deviceName() + " pH 超出适养区间";
            case "SALINITY" -> record.deviceName() + " 盐度异常波动";
            case "FEED_LEVEL" -> record.deviceName() + " 料仓余量低于安全库存";
            case "POWER_LOAD" -> record.deviceName() + " 负载电流异常";
            default -> record.deviceName() + " 遥测异常";
        };
    }

    private String evaluateRiskLevel(String dissolvedOxygen, String ph, String salinity) {
        BigDecimal dissolvedOxygenValue = new BigDecimal(dissolvedOxygen.trim());
        BigDecimal phValue = new BigDecimal(ph.trim());
        BigDecimal salinityValue = new BigDecimal(salinity.trim());

        if (dissolvedOxygenValue.compareTo(new BigDecimal("4.5")) < 0) {
            return "预警";
        }
        if (phValue.compareTo(new BigDecimal("7.6")) < 0 || phValue.compareTo(new BigDecimal("8.4")) > 0) {
            return "预警";
        }
        if (salinityValue.compareTo(new BigDecimal("20")) < 0 || salinityValue.compareTo(new BigDecimal("32")) > 0) {
            return "预警";
        }
        return "正常";
    }

    private FishRaftLayout buildDefaultRaftLayout(List<CageSnapshot> cages) {
        List<FishRaft> rafts = new ArrayList<>(List.of(
                new FishRaft("raft-east", "RAFT-E01", "东排一号", "A", 24, 14, "#84d9ca", new ArrayList<>()),
                new FishRaft("raft-mid", "RAFT-M01", "中排一号", "B", 22, 14, "#5baab9", new ArrayList<>()),
                new FishRaft("raft-west", "RAFT-W01", "西排一号", "C", 22, 14, "#ffd59d", new ArrayList<>())
        ));
        Map<String, FishRaft> raftByPrefix = new HashMap<>();
        for (FishRaft raft : rafts) {
            raftByPrefix.put(raft.serialPrefix(), raft);
        }

        for (CageSnapshot cage : cages) {
            String prefix = inferSerialPrefix(cage.cageCode(), rafts.getFirst().serialPrefix());
            FishRaft targetRaft = raftByPrefix.getOrDefault(prefix, rafts.getFirst());
            int[] position = findAvailablePosition(targetRaft);
            List<FishRaftCage> raftCages = new ArrayList<>(targetRaft.cages());
            raftCages.add(new FishRaftCage(
                    nextLayoutId("cage"),
                    cage.cageCode(),
                    cage.cageCode().replace("CAGE-", ""),
                    position[0],
                    position[1],
                    4,
                    3,
                    cage.speciesName(),
                    cage.status(),
                    cage.operationState()
            ));
            FishRaft nextRaft = new FishRaft(
                    targetRaft.id(),
                    targetRaft.code(),
                    targetRaft.name(),
                    targetRaft.serialPrefix(),
                    targetRaft.width(),
                    targetRaft.height(),
                    targetRaft.tone(),
                    raftCages
            );
            int index = rafts.indexOf(targetRaft);
            rafts.set(index, nextRaft);
            raftByPrefix.put(prefix, nextRaft);
        }

        return new FishRaftLayout(1, currentLayoutTime(), rafts);
    }

    private FishRaftLayout normalizeRaftLayout(FishRaftLayout layout, List<CageSnapshot> cages) {
        if (layout == null || layout.rafts() == null) {
            throw new BadRequestException("鱼排布局不能为空");
        }

        Map<String, CageSnapshot> cageMap = new HashMap<>();
        for (CageSnapshot cage : cages) {
            cageMap.put(cage.cageCode().toUpperCase(), cage);
        }

        List<FishRaft> normalizedRafts = new ArrayList<>();
        Set<String> raftIds = new java.util.HashSet<>();
        Set<String> raftCodes = new java.util.HashSet<>();
        Set<String> placedCages = new java.util.HashSet<>();

        for (int raftIndex = 0; raftIndex < layout.rafts().size(); raftIndex++) {
            FishRaft raft = layout.rafts().get(raftIndex);
            if (raft == null) {
                throw new BadRequestException("鱼排配置不能为空");
            }

            String raftId = blankTo(nextLayoutId("raft"), raft.id());
            String raftCode = blankTo("RAFT-" + String.format("%02d", raftIndex + 1), raft.code()).trim().toUpperCase();
            String raftName = blankTo("鱼排 " + (raftIndex + 1), raft.name()).trim();
            String serialPrefix = blankTo(inferSerialPrefix(raftCode, "X"), raft.serialPrefix()).trim().toUpperCase().substring(0, 1);
            int width = clamp(raft.width(), 8, 48);
            int height = clamp(raft.height(), 6, 32);
            String tone = blankTo(defaultRaftTone(raftIndex), raft.tone()).trim();

            if (!raftIds.add(raftId)) {
                throw new BadRequestException("鱼排标识不能重复");
            }
            if (!raftCodes.add(raftCode)) {
                throw new BadRequestException("鱼排编号不能重复");
            }

            List<FishRaftCage> normalizedCages = new ArrayList<>();
            Set<String> cageIds = new java.util.HashSet<>();
            for (FishRaftCage cage : raft.cages() == null ? List.<FishRaftCage>of() : raft.cages()) {
                if (cage == null) {
                    throw new BadRequestException("鱼排中的网箱配置不能为空");
                }

                String cageId = blankTo(nextLayoutId("cage"), cage.id());
                String cageCode = normalizeCode(cage.cageCode());
                CageSnapshot snapshot = cageMap.get(cageCode);
                if (snapshot == null) {
                    throw new BadRequestException("布局中的网箱不存在: " + cageCode);
                }
                if (!placedCages.add(cageCode)) {
                    throw new BadRequestException("同一网箱不能重复放入多个鱼排: " + cageCode);
                }
                if (!cageIds.add(cageId)) {
                    throw new BadRequestException("同一鱼排内的网箱标识不能重复");
                }

                int cellWidth = clamp(cage.w(), 1, width);
                int cellHeight = clamp(cage.h(), 1, height);
                int x = clamp(cage.x(), 0, Math.max(width - cellWidth, 0));
                int y = clamp(cage.y(), 0, Math.max(height - cellHeight, 0));
                FishRaftCage normalizedCage = new FishRaftCage(
                        cageId,
                        cageCode,
                        blankTo(cageCode.replace("CAGE-", ""), cage.label()).trim(),
                        x,
                        y,
                        cellWidth,
                        cellHeight,
                        snapshot.speciesName(),
                        snapshot.status(),
                        snapshot.operationState()
                );
                if (!canPlace(normalizedCage, normalizedCages)) {
                    throw new BadRequestException("鱼排布局中的网箱发生重叠: " + cageCode);
                }
                normalizedCages.add(normalizedCage);
            }

            normalizedRafts.add(new FishRaft(
                    raftId,
                    raftCode,
                    raftName,
                    serialPrefix,
                    width,
                    height,
                    tone,
                    normalizedCages
            ));
        }

        return new FishRaftLayout(1, currentLayoutTime(), normalizedRafts);
    }

    private FishRaftLayout mergeRaftLayoutWithCages(FishRaftLayout layout, List<CageSnapshot> cages) {
        FishRaftLayout effectiveLayout = layout == null ? buildDefaultRaftLayout(cages) : layout;
        Map<String, CageSnapshot> cageMap = new HashMap<>();
        for (CageSnapshot cage : cages) {
            cageMap.put(cage.cageCode().toUpperCase(), cage);
        }

        List<FishRaft> rafts = new ArrayList<>();
        for (FishRaft raft : effectiveLayout.rafts() == null ? List.<FishRaft>of() : effectiveLayout.rafts()) {
            List<FishRaftCage> mergedCages = new ArrayList<>();
            for (FishRaftCage cage : raft.cages() == null ? List.<FishRaftCage>of() : raft.cages()) {
                CageSnapshot snapshot = cageMap.get(normalizeCode(cage.cageCode()));
                mergedCages.add(new FishRaftCage(
                        cage.id(),
                        normalizeCode(cage.cageCode()),
                        blankTo(normalizeCode(cage.cageCode()).replace("CAGE-", ""), cage.label()).trim(),
                        cage.x(),
                        cage.y(),
                        cage.w(),
                        cage.h(),
                        snapshot == null ? cage.speciesName() : snapshot.speciesName(),
                        snapshot == null ? cage.status() : snapshot.status(),
                        snapshot == null ? cage.operationState() : snapshot.operationState()
                ));
            }
            rafts.add(new FishRaft(
                    raft.id(),
                    raft.code(),
                    raft.name(),
                    raft.serialPrefix(),
                    raft.width(),
                    raft.height(),
                    raft.tone(),
                    mergedCages
            ));
        }

        return new FishRaftLayout(
                effectiveLayout.version() <= 0 ? 1 : effectiveLayout.version(),
                blankTo(currentLayoutTime(), effectiveLayout.updatedAt()),
                rafts
        );
    }

    private boolean canPlace(FishRaftCage candidate, List<FishRaftCage> existing) {
        for (FishRaftCage current : existing) {
            if (intersects(candidate, current)) {
                return false;
            }
        }
        return true;
    }

    private boolean intersects(FishRaftCage left, FishRaftCage right) {
        return !(left.x() + left.w() <= right.x()
                || right.x() + right.w() <= left.x()
                || left.y() + left.h() <= right.y()
                || right.y() + right.h() <= left.y());
    }

    private int[] findAvailablePosition(FishRaft raft) {
        for (int y = 0; y <= raft.height() - 3; y++) {
            for (int x = 0; x <= raft.width() - 4; x++) {
                FishRaftCage candidate = new FishRaftCage("draft", "DRAFT", "DRAFT", x, y, 4, 3, "", "", "");
                if (canPlace(candidate, raft.cages())) {
                    return new int[]{x, y};
                }
            }
        }
        return new int[]{0, 0};
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private String inferSerialPrefix(String code, String fallback) {
        String normalized = blankTo(fallback, code).trim().toUpperCase();
        int index = normalized.lastIndexOf('-');
        if (index >= 0 && index + 1 < normalized.length()) {
            char candidate = normalized.charAt(index + 1);
            if (candidate >= 'A' && candidate <= 'Z') {
                return String.valueOf(candidate);
            }
        }
        for (char current : normalized.toCharArray()) {
            if (current >= 'A' && current <= 'Z') {
                return String.valueOf(current);
            }
        }
        return fallback;
    }

    private String defaultRaftTone(int index) {
        return switch (index % 4) {
            case 1 -> "#5baab9";
            case 2 -> "#ffd59d";
            case 3 -> "#b8d9ff";
            default -> "#84d9ca";
        };
    }

    private String nextLayoutId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String currentLayoutTime() {
        return LocalDateTime.now().format(LAYOUT_TIME_FORMATTER);
    }

    private String blankTo(String fallback, String value) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String requireDictionaryCode(String type, String value, String message) {
        String normalized = value == null ? "" : value.trim();
        boolean matched = dictionaryService.dictionary(type)
                .stream()
                .anyMatch(item -> item.code().equals(normalized));
        if (!matched) {
            throw new BadRequestException(message);
        }
        return normalized;
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }
}
