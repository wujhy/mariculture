package com.mariculture.repository;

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

import java.util.List;

public interface FarmOverviewRepository {

    int countActiveCages();

    int countPendingAlerts();

    int countDueTasks();

    List<CageSnapshot> findCages();

    List<AlertItem> findAlerts();

    List<MobileTask> findMobileTasks();

    List<SpeciesProfile> findSpecies();

    List<FarmingBatch> findBatches();

    List<FeedingPlan> findFeedingPlans();

    List<DeviceAsset> findDevices();

    List<DeviceTelemetryRecord> findDeviceTelemetryRecords();

    FishRaftLayout findRaftLayout();

    List<MaintenanceWorkOrder> findMaintenanceOrders();

    List<SalesOrder> findSalesOrders();

    AnalyticsOverview analyticsOverview();

    List<WaterQualityRecord> findWaterQualityRecords();

    InspectionSubmission saveInspection(InspectionSubmission submission);

    WaterQualityRecord saveWaterQualityRecord(WaterQualityRecord record);

    List<InspectionSubmission> findInspectionHistory();

    CageSnapshot updateCageState(String cageCode, String status, String operationState);

    AlertItem updateAlertStatus(String alertCode, String status);

    MobileTask updateMobileTaskStatus(String taskCode, String status);

    FeedingPlan updateFeedingPlanStatus(String planCode, String status);

    MaintenanceWorkOrder updateMaintenanceOrderStatus(String orderCode, String status);

    SalesOrder updateSalesOrderStatus(String orderCode, String status);

    DeviceTelemetryRecord saveDeviceTelemetry(DeviceTelemetryRecord record);

    FishRaftLayout saveRaftLayout(FishRaftLayout layout);
}
