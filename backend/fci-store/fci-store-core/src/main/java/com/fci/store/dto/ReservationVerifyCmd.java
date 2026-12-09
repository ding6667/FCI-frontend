package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class ReservationVerifyCmd {

    @Schema(description = "转正后的正式订单ID", defaultValue = "0", example = "1")
    private Long orderId;
}