package com.mariculture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MaricultureApplicationTests {

    @org.springframework.beans.factory.annotation.Autowired
    private WebApplicationContext context;

    @org.springframework.beans.factory.annotation.Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private String accessToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        accessToken = authenticate("admin", "Admin@123");
    }

    @Test
    @Order(1)
    void loginReturnsBearerSession() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "dispatcher",
                                  "password": "Dispatch@123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.username").value("dispatcher"))
                .andExpect(jsonPath("$.data.user.role").value("DISPATCHER"));
    }

    @Test
    @Order(2)
    void protectedApiRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }

    @Test
    @Order(3)
    void dashboardSummaryReturnsReadableSeedData() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.farmName").value("东澳外海基地"))
                .andExpect(jsonPath("$.data.activeCages").value(3))
                .andExpect(jsonPath("$.data.pendingAlerts").value(2))
                .andExpect(jsonPath("$.data.dueTasks").value(3));
    }

    @Test
    @Order(4)
    void cageListReturnsReadableChineseContent() throws Exception {
        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-A01"))
                .andExpect(jsonPath("$.data[0].speciesName").value("大黄鱼"))
                .andExpect(jsonPath("$.data[1].status").value("预警"));
    }

    @Test
    @Order(5)
    void batchesAndFeedingPlansExposeExtendedBusinessData() throws Exception {
        mockMvc.perform(withAuth(get("/api/species")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("大黄鱼"))
                .andExpect(jsonPath("$.data[0].commonDiseases").value("刺激隐核虫、弧菌性肠炎"));

        mockMvc.perform(withAuth(get("/api/batches")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].batchCode").value("BATCH-2025-017"))
                .andExpect(jsonPath("$.data[0].speciesName").value("石斑鱼"));

        mockMvc.perform(withAuth(get("/api/feeding-plans")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].planCode").value("FP-260406-01"))
                .andExpect(jsonPath("$.data[0].status").value("待执行"));

        mockMvc.perform(withAuth(get("/api/devices")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deviceCode").value("DEV-AERATOR-02"))
                .andExpect(jsonPath("$.data[0].status").value("离线"));

        mockMvc.perform(withAuth(get("/api/maintenance-orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].orderCode").value("MO-260406-01"))
                .andExpect(jsonPath("$.data[1].status").value("处理中"));

        mockMvc.perform(withAuth(get("/api/sales/orders")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].orderCode").value("SO-260406-01"))
                .andExpect(jsonPath("$.data[0].traceCode").value("TRACE-260406-01"))
                .andExpect(jsonPath("$.data[2].status").value("待发货"));

        mockMvc.perform(withAuth(get("/api/analytics/overview")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSalesAmount").value(522600.0))
                .andExpect(jsonPath("$.data.averageUnitPrice").value(80.4))
                .andExpect(jsonPath("$.data.grossMarginRate").value(29.3))
                .andExpect(jsonPath("$.data.traceabilityCoverageRate").value(100.0));
    }

    @Test
    @Order(6)
    void waterQualityRecordsExposeMonitoringData() throws Exception {
        mockMvc.perform(withAuth(get("/api/water-quality-records")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].recordCode").value("WQ-20260406-003"))
                .andExpect(jsonPath("$.data[0].riskLevel").value("预警"))
                .andExpect(jsonPath("$.data[1].cageCode").value("CAGE-B03"));
    }

    @Test
    @Order(7)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void submitWaterQualityRecordPrependsHistoryAndRefreshesCageSnapshot() throws Exception {
        mockMvc.perform(withAuth(post("/api/water-quality-records"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspector": " 巡检员-21 ",
                                  "cageCode": " cage-a01 ",
                                  "waterTemperature": "22.6",
                                  "dissolvedOxygen": "4.1",
                                  "ph": "7.3",
                                  "salinity": "28.6",
                                  "remark": " 夜间海流变化 "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-A01"))
                .andExpect(jsonPath("$.data.riskLevel").value("预警"))
                .andExpect(jsonPath("$.data.inspector").value("巡检员-21"));

        mockMvc.perform(withAuth(get("/api/water-quality-records")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-A01"))
                .andExpect(jsonPath("$.data[0].ph").value("7.3"));

        mockMvc.perform(withAuth(get("/api/cages")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].dissolvedOxygen").value("4.1"))
                .andExpect(jsonPath("$.data[0].ph").value("7.3"))
                .andExpect(jsonPath("$.data[0].status").value("预警"));
    }

    @Test
    @Order(8)
    void submitWaterQualityRejectsInvalidNumericFieldsWithApiResponse() throws Exception {
        mockMvc.perform(withAuth(post("/api/water-quality-records"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspector": "巡检员-01",
                                  "cageCode": "CAGE-A01",
                                  "waterTemperature": "21.1",
                                  "dissolvedOxygen": "4.8",
                                  "ph": "abc",
                                  "salinity": "28.0"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("pH 必须为数字"));
    }

    @Test
    @Order(9)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void submitInspectionNormalizesPayloadAndPrependsHistory() throws Exception {
        String body = """
                {
                  "inspector": " 巡检员-09 ",
                  "cageCode": " cage-z09 ",
                  "waterTemperature": "20.6",
                  "dissolvedOxygen": "5.8",
                  "remark": " 夜间抽检 "
                }
                """;

        mockMvc.perform(withAuth(post("/api/inspections"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inspector").value("巡检员-09"))
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-Z09"))
                .andExpect(jsonPath("$.data.remark").value("夜间抽检"));

        mockMvc.perform(withAuth(get("/api/inspections")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cageCode").value("CAGE-Z09"))
                .andExpect(jsonPath("$.data[0].inspector").value("巡检员-09"));
    }

    @Test
    @Order(10)
    void submitInspectionRejectsInvalidNumericFieldsWithApiResponse() throws Exception {
        String body = """
                {
                  "inspector": "巡检员-01",
                  "cageCode": "CAGE-A01",
                  "waterTemperature": "20.1",
                  "dissolvedOxygen": "abc"
                }
                """;

        mockMvc.perform(withAuth(post("/api/inspections"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("溶解氧必须为数字"));
    }

    @Test
    @Order(11)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesCageStateAndEvictsDashboardCache() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeCages").value(3));

        mockMvc.perform(withAuth(patch("/api/cages/CAGE-A01/state"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "维护",
                                  "operationState": "停机检查"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cageCode").value("CAGE-A01"))
                .andExpect(jsonPath("$.data.status").value("维护"))
                .andExpect(jsonPath("$.data.operationState").value("停机检查"));

        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeCages").value(2));
    }

    @Test
    @Order(12)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesAlertStatusAndRefreshesDashboardCount() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingAlerts").value(2));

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

        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingAlerts").value(1));
    }

    @Test
    @Order(13)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesTaskStatusAndFiltersCompletedTask() throws Exception {
        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dueTasks").value(3));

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

        mockMvc.perform(withAuth(get("/api/dashboard/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dueTasks").value(2));

        mockMvc.perform(withAuth(get("/api/tasks/mobile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @Order(14)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesFeedingPlanStatus() throws Exception {
        mockMvc.perform(withAuth(patch("/api/feeding-plans/FP-260406-01/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "执行中"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.planCode").value("FP-260406-01"))
                .andExpect(jsonPath("$.data.status").value("执行中"));

        mockMvc.perform(withAuth(get("/api/feeding-plans")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("执行中"));
    }

    @Test
    @Order(15)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesMaintenanceOrderAndSyncsDeviceAsset() throws Exception {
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
    @Order(16)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void demoModeUpdatesSalesOrderStatusAndRefreshesAnalytics() throws Exception {
        mockMvc.perform(withAuth(get("/api/analytics/overview")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signedOrderRate").value(33.3));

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
    @Order(17)
    void updateTaskStatusRejectsInvalidValue() throws Exception {
        mockMvc.perform(withAuth(patch("/api/tasks/mobile/TASK-1001/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "完成中"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("任务状态不正确"));
    }

    @Test
    @Order(18)
    void updateCageStateRejectsInvalidStatus() throws Exception {
        mockMvc.perform(withAuth(patch("/api/cages/CAGE-A01/state"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "停用",
                                  "operationState": "待确认"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("网箱状态不正确"));
    }

    @Test
    @Order(19)
    void updateFeedingPlanStatusRejectsInvalidValue() throws Exception {
        mockMvc.perform(withAuth(patch("/api/feeding-plans/FP-260406-01/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已暂停"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("投喂计划状态不正确"));
    }

    @Test
    @Order(20)
    void updateMaintenanceOrderStatusRejectsInvalidValue() throws Exception {
        mockMvc.perform(withAuth(patch("/api/maintenance-orders/MO-260406-01/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已暂停"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("工单状态不正确"));
    }

    @Test
    @Order(21)
    void updateSalesOrderStatusRejectsInvalidValue() throws Exception {
        mockMvc.perform(withAuth(patch("/api/sales/orders/SO-260404-03/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "已取消"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("订单状态不正确"));
    }

    @Test
    @Order(22)
    void updateAlertStatusReturnsNotFoundWhenAlertMissing() throws Exception {
        mockMvc.perform(withAuth(patch("/api/alerts/ALERT-404/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "处理中"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("未找到告警: ALERT-404"));
    }

    @Test
    @Order(23)
    void updateFeedingPlanStatusReturnsNotFoundWhenPlanMissing() throws Exception {
        mockMvc.perform(withAuth(patch("/api/feeding-plans/FP-404/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "执行中"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("未找到投喂计划: FP-404"));
    }

    @Test
    @Order(24)
    void updateMaintenanceOrderStatusReturnsNotFoundWhenOrderMissing() throws Exception {
        mockMvc.perform(withAuth(patch("/api/maintenance-orders/MO-404/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "处理中"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("未找到保养工单: MO-404"));
    }

    @Test
    @Order(25)
    void updateSalesOrderStatusReturnsNotFoundWhenOrderMissing() throws Exception {
        mockMvc.perform(withAuth(patch("/api/sales/orders/SO-404/status"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "运输中"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("未找到销售订单: SO-404"));
    }

    @Test
    @Order(26)
    void rootPathRedirectsToAdminEntry() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"));
    }

    @Test
    @Order(27)
    void adminPathRedirectsToTrailingSlashEntry() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/"));
    }

    private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder requestBuilder) {
        return requestBuilder.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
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
}
