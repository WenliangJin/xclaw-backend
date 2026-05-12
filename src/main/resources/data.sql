-- 初始化xclaw_instance表
CREATE TABLE IF NOT EXISTS xclaw_instance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键id',
    name VARCHAR(100) NOT NULL COMMENT '实例名称',
    user_name VARCHAR(100) NOT NULL COMMENT '用户名',
    user_id VARCHAR(100) COMMENT '用户id',
    container_id VARCHAR(100) COMMENT '容器id',
    ip VARCHAR(100) COMMENT 'ip地址',
    status VARCHAR(30) NOT NULL DEFAULT 'CREATING' COMMENT '状态',
    port INT COMMENT '端口',
    config_json TEXT COMMENT '配置json',
    description VARCHAR(500) COMMENT '描述',
    error_msg VARCHAR(500) COMMENT '错误信息',
    type VARCHAR(20) NOT NULL DEFAULT 'openclaw' COMMENT '类型',
    deploy_type VARCHAR(20) DEFAULT 'docker' COMMENT '部署类型：docker/vm',
    gateway_token VARCHAR(255) COMMENT '网关token',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除：0-未删除，1-已删除',
    created_by VARCHAR(100) COMMENT '创建人',
    updated_by VARCHAR(100) COMMENT '修改人',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间'
);

-- 插入测试数据
INSERT INTO xclaw_instance (name, user_name, user_id, container_id, ip, port, status, type, deploy_type, description)
VALUES
    ('测试实例001', 'demo_user', 'user_001', 'test-container-001', '127.0.0.1', 8003, 'RUNNING', 'openclaw', 'local', '本地测试实例'),
    ('测试实例002', 'demo_user', 'user_001', 'test-container-002', '127.0.0.1', 18789, 'RUNNING', 'openclaw', 'local', '本地OpenClaw实例');
