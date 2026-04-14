package com.mariculture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("sqlite")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MaricultureSqliteIntegrationTests {

    private static final String SQLITE_URL = createSqliteUrl();

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private String accessToken;

    @DynamicPropertySource
    static void sqliteProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> SQLITE_URL);
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        accessToken = authenticate("admin", "Admin@123");
    }

    @Test
    @Order(1)
    void sqliteProfileLoadsSeededOperationalData() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeCages").value(3))
                .andExpect(jsonPath("$.data.pendingAlerts").value(2))
                .andExpect(jsonPath("$.data.dueTasks").value(3))
                .andExpect(jsonPath("$.data.farmName").value("东澳外海基地"));

        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-A01"))
                .andExpect(jsonPath("$.data[0].speciesName").value("大黄鱼"))
                .andExpect(jsonPath("$.data[3].operationState").value("设备保养"));

        mockMvc.perform(withAuth(get("/api/tasks/mobile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].taskCode").value("TASK-1001"))
                .andExpect(jsonPath("$.data[0].status").value("待处理"));

        mockMvc.perform(withAuth(get("/api/species")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data[0].name").value("大黄鱼"))
                .andExpect(jsonPath("$.data[0].commonDiseases").value("刺激隐核虫、弧菌性肠炎"));

        mockMvc.perform(withAuth(get("/api/batches")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].batchCode").value("BATCH-2025-017"));

        mockMvc.perform(withAuth(get("/api/feeding-plans")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[1].status").value("执行中"));

        mockMvc.perform(withAuth(get("/api/devices")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data[0].deviceCode").value("DEV-AERATOR-02"))
                .andExpect(jsonPath("$.data[1].status").value("检修中"));

        mockMvc.perform(withAuth(get("/api/maintenance-orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].orderCode").value("MO-260406-01"))
                .andExpect(jsonPath("$.data[2].status").value("已完成"));

        mockMvc.perform(withAuth(get("/api/sales/orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].orderCode").value("SO-260406-01"))
                .andExpect(jsonPath("$.data[1].status").value("运输中"));

        mockMvc.perform(withAuth(get("/api/analytics/overview")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSalesAmount").value(522600.0))
                .andExpect(jsonPath("$.data.signedOrderRate").value(33.3))
                .andExpect(jsonPath("$.data.maintenanceCompletionRate").value(33.3));

        mockMvc.perform(withAuth(get("/api/water-quality-records")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].riskLevel").value("预警"));

        mockMvc.perform(withAuth(get("/api/dictionaries")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alert_status[0].code").value("未处理"))
                .andExpect(jsonPath("$.data.telemetry_metric[0].code").value("DISSOLVED_OXYGEN"))
                .andExpect(jsonPath("$.data.sales_order_status[2].label").value("已签收"));
    }

    @Test
    @Order(2)
    void sqliteProfilePersistsSubmittedInspection() throws Exception {
        String body = """
                {
                  "inspector": "巡检员-11",
                  "cageCode": " cage-x01 ",
                  "waterTemperature": "19.8",
                  "dissolvedOxygen": "6.2",
                  "remark": " 夜巡补录 "
                }
                """;

        mockMvc.perform(withAuth(post("/api/inspections"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-X01"))
                .andExpect(jsonPath("$.data.remark").value("夜巡补录"));

        mockMvc.perform(withAuth(get("/api/inspections")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-X01"))
                .andExpect(jsonPath("$.data[0].inspector").value("巡检员-11"));
    }

    @Test
    @Order(3)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void sqliteProfileUpdatesOperationalStatusesAndRefreshesDashboardCounts() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingAlerts").value(2))
                .andExpect(jsonPath("$.data.dueTasks").value(3));

        mockMvc.perform(withAuth(patch("/api/alerts/ALERT-240501/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已处理"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alertCode").value("ALERT-240501"))
                .andExpect(jsonPath("$.data.status").value("已处理"));

        mockMvc.perform(withAuth(patch("/api/tasks/mobile/TASK-1002/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已完成"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskCode").value("TASK-1002"))
                .andExpect(jsonPath("$.data.status").value("已完成"));

        mockMvc.perform(withAuth(patch("/api/cages/CAGE-A02/state"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "正常",
                                  "operationState": "复检完成"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-A02"))
                .andExpect(jsonPath("$.data.status").value("正常"))
                .andExpect(jsonPath("$.data.operationState").value("复检完成"));

        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingAlerts").value(1))
                .andExpect(jsonPath("$.data.dueTasks").value(2));

        mockMvc.perform(withAuth(get("/api/tasks/mobile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[1].status").value("正常"))
                .andExpect(jsonPath("$.data[1].operationState").value("复检完成"));
    }

    @Test
    @Order(4)
    void sqliteProfilePersistsWaterQualityRecordAndUpdatesCageMetrics() throws Exception {
        mockMvc.perform(withAuth(post("/api/water-quality-records"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspector": "巡检员-07",
                                  "cageCode": " cage-b03 ",
                                  "waterTemperature": "23.0",
                                  "dissolvedOxygen": "4.4",
                                  "ph": "7.5",
                                  "salinity": "30.2",
                                  "remark": " 午后浪涌偏大 "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-B03"))
                .andExpect(jsonPath("$.data.riskLevel").value("预警"));

        mockMvc.perform(withAuth(get("/api/water-quality-records")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-B03"))
                .andExpect(jsonPath("$.data[0].ph").value("7.5"));

        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[2].dissolvedOxygen").value("4.4"))
                .andExpect(jsonPath("$.data[2].ph").value("7.5"));
    }

    @Test
    @Order(5)
    void sqliteProfilePersistsFeedingPlanStatusUpdate() throws Exception {
        mockMvc.perform(withAuth(patch("/api/feeding-plans/FP-260406-01/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已执行"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.planCode").value("FP-260406-01"))
                .andExpect(jsonPath("$.data.status").value("已执行"));

        mockMvc.perform(withAuth(get("/api/feeding-plans")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("已执行"));
    }

    @Test
    @Order(6)
    void sqliteProfilePersistsMaintenanceOrderStatusUpdateAndSyncsDevice() throws Exception {
        mockMvc.perform(withAuth(patch("/api/maintenance-orders/MO-260406-01/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "处理中"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderCode").value("MO-260406-01"))
                .andExpect(jsonPath("$.data.status").value("处理中"));

        mockMvc.perform(withAuth(get("/api/maintenance-orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("处理中"));

        mockMvc.perform(withAuth(get("/api/devices")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("检修中"));
    }

    @Test
    @Order(7)
    void sqliteProfilePersistsSalesOrderStatusUpdateAndRefreshesAnalytics() throws Exception {
        mockMvc.perform(withAuth(patch("/api/sales/orders/SO-260404-03/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已签收"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderCode").value("SO-260404-03"))
                .andExpect(jsonPath("$.data.status").value("已签收"))
                .andExpect(jsonPath("$.data.coldChainStatus").value("已回传"));

        mockMvc.perform(withAuth(get("/api/sales/orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[2].status").value("已签收"))
                .andExpect(jsonPath("$.data[2].coldChainStatus").value("已回传"));

        mockMvc.perform(withAuth(get("/api/analytics/overview")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signedOrderRate").value(66.7));
    }

    @Test
    @Order(8)
    void sqliteProfileReturnsPermissionsAndRestrictsUnauthorizedRoles() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "admin",
                                  "password": "Admin@123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.user.permissions", hasItem("AUDIT_VIEW")))
                .andExpect(jsonPath("$.data.user.permissions", hasItem("SALES_MANAGE")));

        String inspectorToken = authenticate("inspector", "Inspect@123");
        String dispatcherToken = authenticate("dispatcher", "Dispatch@123");

        mockMvc.perform(withAuth(get("/api/devices"), inspectorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("当前账号没有对应操作权限"));

        mockMvc.perform(withAuth(get("/api/audit-logs"), inspectorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(withAuth(patch("/api/sales/orders/SO-260404-03/status"), dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "运输中"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("当前账号没有对应操作权限"));
    }

    @Test
    @Order(9)
    void sqliteProfileRecordsAuditLogsForMutations() throws Exception {
        mockMvc.perform(withAuth(patch("/api/alerts/ALERT-240501/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "处理中"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alertCode").value("ALERT-240501"));

        mockMvc.perform(withAuth(get("/api/audit-logs?limit=5")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("更新告警状态"))
                .andExpect(jsonPath("$.data[0].username").value("admin"))
                .andExpect(jsonPath("$.data[0].requestPath").value("/api/alerts/ALERT-240501/status"))
                .andExpect(jsonPath("$.data[0].result").value("成功"))
                .andExpect(jsonPath("$.data[0].responseStatus").value(200));
    }

    @Test
    @Order(10)
    void sqliteProfileExportsCsvReports() throws Exception {
        mockMvc.perform(withAuth(get("/api/reports/sales.csv")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("mariculture-sales-report")))
                .andExpect(content().string(containsString("销售追溯报表")))
                .andExpect(content().string(containsString("SO-260406-01")));

        mockMvc.perform(withAuth(get("/api/reports/operations.csv")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("mariculture-operations-report")))
                .andExpect(content().string(containsString("运维日报")))
                .andExpect(content().string(containsString("告警中心")));

        mockMvc.perform(withAuth(patch("/api/tasks/mobile/TASK-1001/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "处理中"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(withAuth(get("/api/reports/audit.csv")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("mariculture-audit-report")))
                .andExpect(content().string(containsString("操作审计报表")))
                .andExpect(content().string(containsString("更新任务状态")));
    }

    @Test
    @Order(11)
    void sqliteProfilePersistsDeviceTelemetryAndRefreshesOperations() throws Exception {
        String dispatcherToken = authenticate("dispatcher", "Dispatch@123");

        mockMvc.perform(withAuth(post("/api/devices/DEV-SENSOR-07/telemetry"), dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "metricCode": "DISSOLVED_OXYGEN",
                                  "metricValue": "4.1",
                                  "remark": "夜间浪涌后自动回传",
                                  "recordedAt": "2026-04-06T22:10:00"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deviceCode").value("DEV-SENSOR-07"))
                .andExpect(jsonPath("$.data.metricCode").value("DISSOLVED_OXYGEN"))
                .andExpect(jsonPath("$.data.riskLevel").value("预警"));

        mockMvc.perform(withAuth(get("/api/device-telemetry")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deviceCode").value("DEV-SENSOR-07"))
                .andExpect(jsonPath("$.data[0].metricValue").value("4.1"));

        mockMvc.perform(withAuth(get("/api/devices")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[3].lastReadingAt").value("2026-04-06 22:10"))
                .andExpect(jsonPath("$.data[3].status").value("在线"));

        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[2].dissolvedOxygen").value("4.1"))
                .andExpect(jsonPath("$.data[2].status").value("预警"));

        mockMvc.perform(withAuth(get("/api/alerts")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7 号水质传感器 溶解氧低于阈值")));

        mockMvc.perform(withAuth(get("/api/audit-logs?limit=10")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("提交设备遥测")))
                .andExpect(content().string(containsString("dispatcher")));
    }

    @Test
    @Order(12)
    void sqliteProfileUpdatesDictionaryDisplayFieldsAndRestrictsManagePermission() throws Exception {
        mockMvc.perform(withAuth(patch("/api/dictionaries/telemetry_metric/PH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "pH 值",
                                  "description": "酸碱度复核指标",
                                  "sortOrder": 12
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("PH"))
                .andExpect(jsonPath("$.data.label").value("pH 值"))
                .andExpect(jsonPath("$.data.description").value("酸碱度复核指标"))
                .andExpect(jsonPath("$.data.sortOrder").value(12));

        mockMvc.perform(withAuth(get("/api/dictionaries/telemetry_metric")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[1].code").value("PH"))
                .andExpect(jsonPath("$.data[1].label").value("pH 值"));

        String dispatcherToken = authenticate("dispatcher", "Dispatch@123");
        mockMvc.perform(withAuth(patch("/api/dictionaries/telemetry_metric/PH"), dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "pH",
                                  "description": "酸碱度",
                                  "sortOrder": 20
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder requestBuilder) {
        return requestBuilder.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
    }

    private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder requestBuilder, String token) {
        return requestBuilder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private String authenticate(String username, String password) {
        try {
            String responseBody = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "username": "%s",
                                      "password": "%s"
                                    }
                                    """.formatted(username, password)))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            JsonNode root = objectMapper.readTree(responseBody);
            return root.path("data").path("accessToken").asText();
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to authenticate test user", exception);
        }
    }

    private static String createSqliteUrl() {
        try {
            Path directory = Files.createTempDirectory("mariculture-sqlite-it-");
            return "jdbc:sqlite:" + directory.resolve("mariculture-" + UUID.randomUUID() + ".db")
                    .toString()
                    .replace('\\', '/');
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create sqlite test database path", exception);
        }
    }
}
