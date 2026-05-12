package com.xclaw.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xclaw.backend.entity.XclawInstance;
import com.xclaw.backend.service.XclawInstanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 实例管理Controller
 */
@Slf4j
@RestController
@RequestMapping("/xclaw/api/instance")
@CrossOrigin(origins = "*")
public class InstanceController {

    @Resource
    private XclawInstanceService instanceService;

    /**
     * 获取用户的实例列表
     */
    @GetMapping("/list")
    public Map<String, Object> list(@RequestParam String userId) {
        List<XclawInstance> list = instanceService.getByUserId(userId);
        return Map.of(
                "code", 200,
                "message", "success",
                "data", list
        );
    }

    /**
     * 获取单个实例详情
     */
    @GetMapping("/{id}")
    public Map<String, Object> getById(@PathVariable Long id) {
        XclawInstance instance = instanceService.getById(id);
        if (instance == null) {
            return Map.of(
                    "code", 404,
                    "message", "实例不存在"
            );
        }
        return Map.of(
                "code", 200,
                "message", "success",
                "data", instance
        );
    }

    /**
     * 创建实例
     */
    @PostMapping("/create")
    public Map<String, Object> create(@RequestBody XclawInstance instance) {
        instance.setStatus("CREATING");
        instance.setType("openclaw");
        instance.setCreatedAt(LocalDateTime.now());
        instance.setUpdatedAt(LocalDateTime.now());
        instance.setDeleted(0);

        instanceService.save(instance);
        log.info("[Instance] 创建实例: id={}, name={}", instance.getId(), instance.getName());

        return Map.of(
                "code", 200,
                "message", "创建成功",
                "data", instance
        );
    }

    /**
     * 更新实例
     */
    @PostMapping("/update")
    public Map<String, Object> update(@RequestBody XclawInstance instance) {
        instance.setUpdatedAt(LocalDateTime.now());
        instanceService.updateById(instance);

        log.info("[Instance] 更新实例: id={}", instance.getId());

        return Map.of(
                "code", 200,
                "message", "更新成功",
                "data", instance
        );
    }

    /**
     * 删除实例
     */
    @PostMapping("/delete/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        instanceService.removeById(id);
        log.info("[Instance] 删除实例: id={}", id);

        return Map.of(
                "code", 200,
                "message", "删除成功"
        );
    }

    /**
     * 更新实例状态
     */
    @PostMapping("/status/{id}")
    public Map<String, Object> updateStatus(@PathVariable Long id, @RequestParam String status) {
        XclawInstance instance = instanceService.getById(id);
        if (instance == null) {
            return Map.of(
                    "code", 404,
                    "message", "实例不存在"
            );
        }

        instance.setStatus(status);
        instance.setUpdatedAt(LocalDateTime.now());
        instanceService.updateById(instance);

        log.info("[Instance] 更新实例状态: id={}, status={}", id, status);

        return Map.of(
                "code", 200,
                "message", "状态更新成功"
        );
    }

    /**
     * 获取所有实例（管理用）
     */
    @GetMapping("/all")
    public Map<String, Object> getAll() {
        List<XclawInstance> list = instanceService.list(
                new LambdaQueryWrapper<XclawInstance>()
                        .eq(XclawInstance::getDeleted, 0)
                        .orderByDesc(XclawInstance::getCreatedAt)
        );
        return Map.of(
                "code", 200,
                "message", "success",
                "data", list
        );
    }
}
