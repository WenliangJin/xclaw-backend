package com.xclaw.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户-OpenClaw实例关联表
 */
@Data
@TableName("xclaw_instance")
public class XclawInstance {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 实例名称
     */
    private String name;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 容器ID
     */
    private String containerId;

    /**
     * IP地址
     */
    private String ip;

    /**
     * 状态
     */
    private String status;

    /**
     * 端口
     */
    private Integer port;

    /**
     * 配置JSON
     */
    private String configJson;

    /**
     * 描述
     */
    private String description;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 类型
     */
    private String type;

    /**
     * 部署类型：docker/vm
     */
    private String deployType;

    /**
     * 网关token
     */
    private String gatewayToken;

    /**
     * 是否删除：0-未删除，1-已删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 修改人
     */
    private String updatedBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
