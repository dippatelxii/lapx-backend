package com.lapx.dto.response;

import com.lapx.entity.Laptop;

import java.math.BigDecimal;

public record LaptopDto(
        Long id, String lapxId, String title, String brand, String series, String model,
        String condition, String sourceSite, String productUrl,
        BigDecimal priceCad, BigDecimal totalPriceCad,
        String cpuBrand, String cpuFamily, String cpuModel,
        String gpuModel, Integer ramGb, Integer storageGb, String storageType,
        BigDecimal screenIn, String resolution, Boolean touchscreen, String os,
        String groupId) {

    public static LaptopDto from(Laptop l) {
        return new LaptopDto(
                l.getId(), l.getLapxId(), l.getTitle(), l.getBrand(), l.getSeries(), l.getModel(),
                l.getCondition(), l.getSourceSite(), l.getProductUrl(),
                l.getPriceCad(), l.getTotalPriceCad(),
                l.getCpuBrand(), l.getCpuFamily(), l.getCpuModel(),
                l.getGpuModel(), l.getRamGb(), l.getStorageGb(), l.getStorageType(),
                l.getScreenIn(), l.getResolution(), l.getTouchscreen(), l.getOs(),
                l.getGroupId());
    }
}
