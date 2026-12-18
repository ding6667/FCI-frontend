package com.fci.store.api.dto;

import java.math.BigDecimal;

/**
 * 门店配送信息：供 OMP 侧 Feign 获取门店配送范围与时效承诺所需的基础字段。
 */
public record StoreDelivery(Long id, String storeCode, String storeName,
                            BigDecimal longitude, BigDecimal latitude,
                            Integer supportsDelivery, String businessHours) {
}