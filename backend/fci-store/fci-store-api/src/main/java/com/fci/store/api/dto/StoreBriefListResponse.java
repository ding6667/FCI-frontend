package com.fci.store.api.dto;

import java.util.List;

public record StoreBriefListResponse(String code, String message, List<StoreBrief> data) {
}