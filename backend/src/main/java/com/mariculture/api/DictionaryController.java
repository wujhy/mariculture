package com.mariculture.api;

import com.mariculture.auth.AppPermission;
import com.mariculture.auth.AuditAction;
import com.mariculture.auth.RequiresPermission;
import com.mariculture.model.DictionaryItem;
import com.mariculture.service.AppDictionaryService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DictionaryController {

    private final AppDictionaryService dictionaryService;

    public DictionaryController(AppDictionaryService dictionaryService) {
        this.dictionaryService = dictionaryService;
    }

    @GetMapping("/dictionaries")
    @RequiresPermission(AppPermission.DICTIONARY_VIEW)
    @Operation(summary = "获取后台业务字典")
    public ApiResponse<Map<String, List<DictionaryItem>>> dictionaries() {
        return ApiResponse.ok(dictionaryService.dictionaries());
    }

    @GetMapping("/dictionaries/{type}")
    @RequiresPermission(AppPermission.DICTIONARY_VIEW)
    @Operation(summary = "获取指定业务字典")
    public ApiResponse<List<DictionaryItem>> dictionary(@PathVariable String type) {
        return ApiResponse.ok(dictionaryService.dictionary(type));
    }

    @PatchMapping("/dictionaries/{type}/{code}")
    @RequiresPermission(AppPermission.DICTIONARY_MANAGE)
    @AuditAction("更新系统字典")
    @Operation(summary = "更新系统字典展示项")
    public ApiResponse<DictionaryItem> updateDictionaryItem(
            @PathVariable String type,
            @PathVariable String code,
            @Valid @RequestBody DictionaryItemRequest request) {
        return ApiResponse.ok(dictionaryService.updateDictionaryItem(
                type,
                code,
                request.label(),
                request.description(),
                request.sortOrder()
        ));
    }

    public record DictionaryItemRequest(
            @NotBlank(message = "请填写字典显示名称")
            String label,
            String description,
            @PositiveOrZero(message = "排序值不能为负数")
            Integer sortOrder
    ) {
    }
}
