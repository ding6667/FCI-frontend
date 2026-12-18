package com.fci.omp.api.service;

import com.fci.omp.api.dto.ChannelSellableResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(contextId = "remoteOmpService", name = "fci-omp",
		path = "/inner/omp", url = "${fci.omp.base-url}")
public interface RemoteOmpService {

	@GetMapping("/sellable")
	ChannelSellableResponse sellable(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam("channel") String channel);
}