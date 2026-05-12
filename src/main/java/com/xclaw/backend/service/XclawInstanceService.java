package com.xclaw.backend.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xclaw.backend.entity.XclawInstance;
import com.xclaw.backend.mapper.XclawInstanceMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * XclawInstance Service
 */
@Service
public class XclawInstanceService extends ServiceImpl<XclawInstanceMapper, XclawInstance> {

    /**
     * 根据用户ID获取实例列表
     */
    public List<XclawInstance> getByUserId(String userId) {
        return lambdaQuery()
                .eq(XclawInstance::getUserId, userId)
                .eq(XclawInstance::getDeleted, 0)
                .list();
    }

    /**
     * 根据容器ID获取实例
     */
    public XclawInstance getByContainerId(String containerId) {
        return lambdaQuery()
                .eq(XclawInstance::getContainerId, containerId)
                .eq(XclawInstance::getDeleted, 0)
                .one();
    }

    /**
     * 根据IP和端口获取实例
     */
    public XclawInstance getByIpAndPort(String ip, Integer port) {
        return lambdaQuery()
                .eq(XclawInstance::getIp, ip)
                .eq(XclawInstance::getPort, port)
                .eq(XclawInstance::getDeleted, 0)
                .one();
    }
}
