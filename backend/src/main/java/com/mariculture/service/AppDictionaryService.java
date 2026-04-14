package com.mariculture.service;

import com.mariculture.api.BadRequestException;
import com.mariculture.api.ResourceNotFoundException;
import com.mariculture.model.DictionaryItem;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AppDictionaryService {

    private static final Map<String, List<DictionaryItem>> FALLBACK_DICTIONARIES = createFallbackDictionaries();

    private final JdbcTemplate jdbcTemplate;
    private final Map<String, List<DictionaryItem>> memoryDictionaries = copyDictionaries(FALLBACK_DICTIONARIES);

    public AppDictionaryService(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
        this.jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    }

    public Map<String, List<DictionaryItem>> dictionaries() {
        if (jdbcTemplate == null || !dictionaryTableExists()) {
            return copyDictionaries(memoryDictionaries);
        }

        try {
            List<DictionaryItem> items = jdbcTemplate.query("""
                    select dict_type, item_code, item_label, item_description, sort_order
                    from app_dictionary
                    where enabled = 1
                    order by dict_type, sort_order, id
                    """, (rs, rowNum) -> new DictionaryItem(
                    rs.getString("dict_type"),
                    rs.getString("item_code"),
                    rs.getString("item_label"),
                    rs.getString("item_description"),
                    rs.getObject("sort_order", Integer.class)
            ));
            return groupItems(items);
        } catch (DataAccessException exception) {
            return copyDictionaries(memoryDictionaries);
        }
    }

    public List<DictionaryItem> dictionary(String type) {
        return dictionaries().getOrDefault(type, List.of());
    }

    public DictionaryItem updateDictionaryItem(String type, String code, String label, String description, Integer sortOrder) {
        String normalizedType = normalize(type, "字典类型不能为空");
        String normalizedCode = normalize(code, "字典编码不能为空");
        String normalizedLabel = normalize(label, "字典显示名称不能为空");
        String normalizedDescription = description == null ? "" : description.trim();
        int normalizedSortOrder = sortOrder == null ? 0 : sortOrder;

        if (jdbcTemplate != null && dictionaryTableExists()) {
            int updated = jdbcTemplate.update("""
                    update app_dictionary
                    set item_label = ?, item_description = ?, sort_order = ?
                    where dict_type = ? and item_code = ?
                    """, normalizedLabel, normalizedDescription, normalizedSortOrder, normalizedType, normalizedCode);
            if (updated == 0) {
                throw new ResourceNotFoundException("未找到字典项: " + normalizedType + "/" + normalizedCode);
            }
            return dictionary(normalizedType).stream()
                    .filter(item -> item.code().equals(normalizedCode))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("未找到字典项: " + normalizedType + "/" + normalizedCode));
        }

        synchronized (memoryDictionaries) {
            List<DictionaryItem> items = new ArrayList<>(memoryDictionaries.getOrDefault(normalizedType, List.of()));
            boolean matched = false;
            for (int index = 0; index < items.size(); index++) {
                DictionaryItem current = items.get(index);
                if (current.code().equals(normalizedCode)) {
                    DictionaryItem updated = new DictionaryItem(
                            current.type(),
                            current.code(),
                            normalizedLabel,
                            normalizedDescription,
                            normalizedSortOrder
                    );
                    items.set(index, updated);
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                throw new ResourceNotFoundException("未找到字典项: " + normalizedType + "/" + normalizedCode);
            }
            items.sort(Comparator.comparing(item -> item.sortOrder() == null ? 0 : item.sortOrder()));
            memoryDictionaries.put(normalizedType, items);
            return items.stream()
                    .filter(item -> item.code().equals(normalizedCode))
                    .findFirst()
                    .orElseThrow();
        }
    }

    private boolean dictionaryTableExists() {
        try {
            Integer matches = jdbcTemplate.queryForObject(
                    "select count(*) from sqlite_master where type = 'table' and name = ?",
                    Integer.class,
                    "app_dictionary"
            );
            return matches != null && matches > 0;
        } catch (DataAccessException exception) {
            return false;
        }
    }

    private static Map<String, List<DictionaryItem>> groupItems(List<DictionaryItem> items) {
        Map<String, List<DictionaryItem>> grouped = new LinkedHashMap<>();
        for (DictionaryItem item : items) {
            grouped.computeIfAbsent(item.type(), ignored -> new java.util.ArrayList<>()).add(item);
        }
        return grouped;
    }

    private static Map<String, List<DictionaryItem>> copyDictionaries(Map<String, List<DictionaryItem>> source) {
        Map<String, List<DictionaryItem>> copy = new LinkedHashMap<>();
        source.forEach((key, value) -> copy.put(key, new ArrayList<>(value)));
        return copy;
    }

    private static String normalize(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(message);
        }
        return value.trim();
    }

    private static Map<String, List<DictionaryItem>> createFallbackDictionaries() {
        Map<String, List<DictionaryItem>> dictionaries = new LinkedHashMap<>();
        dictionaries.put("priority", List.of(
                item("priority", "高优先级", "高优先级", "需要立即处理", 10),
                item("priority", "中优先级", "中优先级", "当班跟进", 20),
                item("priority", "低优先级", "低优先级", "例行关注", 30)
        ));
        dictionaries.put("alert_status", List.of(
                item("alert_status", "未处理", "未处理", "尚未进入处置", 10),
                item("alert_status", "处理中", "处理中", "已分派或正在处理", 20),
                item("alert_status", "已处理", "已处理", "已完成闭环", 30)
        ));
        dictionaries.put("task_status", workflowStatus("task_status", "任务状态"));
        dictionaries.put("maintenance_status", workflowStatus("maintenance_status", "工单状态"));
        dictionaries.put("cage_status", List.of(
                item("cage_status", "预警", "预警", "需要复检或处置", 10),
                item("cage_status", "维护", "维护", "暂停生产作业", 20),
                item("cage_status", "正常", "正常", "可正常生产", 30)
        ));
        dictionaries.put("feeding_status", List.of(
                item("feeding_status", "待执行", "待执行", "等待投喂", 10),
                item("feeding_status", "执行中", "执行中", "正在投喂", 20),
                item("feeding_status", "已执行", "已执行", "已完成投喂", 30)
        ));
        dictionaries.put("device_status", List.of(
                item("device_status", "离线", "离线", "设备不可用", 10),
                item("device_status", "检修中", "检修中", "设备保养或维修", 20),
                item("device_status", "在线", "在线", "设备在线", 30)
        ));
        dictionaries.put("sales_order_status", List.of(
                item("sales_order_status", "待发货", "待发货", "等待出库", 10),
                item("sales_order_status", "运输中", "运输中", "冷链配送中", 20),
                item("sales_order_status", "已签收", "已签收", "客户已签收", 30)
        ));
        dictionaries.put("cold_chain_status", List.of(
                item("cold_chain_status", "待出库", "待出库", "等待冷链出库", 10),
                item("cold_chain_status", "运输中", "运输中", "冷链运输中", 20),
                item("cold_chain_status", "已回传", "已回传", "冷链记录已回传", 30)
        ));
        dictionaries.put("risk_level", List.of(
                item("risk_level", "预警", "预警", "指标超出阈值", 10),
                item("risk_level", "正常", "正常", "指标正常", 20)
        ));
        dictionaries.put("telemetry_metric", List.of(
                item("telemetry_metric", "DISSOLVED_OXYGEN", "溶解氧", "单位 mg/L", 10),
                item("telemetry_metric", "PH", "pH", "酸碱度", 20),
                item("telemetry_metric", "SALINITY", "盐度", "单位 ppt", 30),
                item("telemetry_metric", "FEED_LEVEL", "料仓余量", "单位 %", 40),
                item("telemetry_metric", "POWER_LOAD", "负载电流", "单位 A", 50)
        ));
        return dictionaries;
    }

    private static List<DictionaryItem> workflowStatus(String type, String prefix) {
        return List.of(
                item(type, "待处理", "待处理", prefix + "尚未处理", 10),
                item(type, "处理中", "处理中", prefix + "正在处理", 20),
                item(type, "已完成", "已完成", prefix + "已完成", 30)
        );
    }

    private static DictionaryItem item(String type, String code, String label, String description, int sortOrder) {
        return new DictionaryItem(type, code, label, description, sortOrder);
    }
}
