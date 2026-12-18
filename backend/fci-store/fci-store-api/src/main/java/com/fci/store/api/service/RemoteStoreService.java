package com.fci.store.api.service;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.fci.store.api.dto.StoreBriefListResponse;
import com.fci.store.api.dto.StoreBriefResponse;
import com.fci.store.api.dto.StoreDeliveryResponse;

@FeignClient(contextId = "remoteStoreService", name = "fci-store",
             path = "/inner/store", url = "${fci.store.base-url}")
public interface RemoteStoreService {

    @GetMapping("/brief")
    StoreBriefResponse brief(@RequestParam("id") Long id);

    @GetMapping("/briefs")
    StoreBriefListResponse briefs(@RequestParam("ids") List<Long> ids);

    @GetMapping("/delivery")
    StoreDeliveryResponse delivery(@RequestParam("storeId") Long storeId);
}