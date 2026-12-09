package com.fci.store.service;

import com.fci.store.dto.EmployeeVO;
import com.fci.store.dto.HandoverCmd;
import com.fci.store.dto.ShiftScheduleCmd;

import java.time.LocalDate;

/**
 * STORE 排班与交接权威契约（C-AUTH-DESIGN@1）。
 *
 * <p>
 * 复用既有 {@link CounterShiftService} 与 {@link ShiftHandoverService} 的持久化实现，
 * 本门面只统一对外方法签名、动作路径与错误码口径。
 * </p>
 */
public interface ShiftService {

    String schedule(ShiftScheduleCmd cmd);

    void handover(HandoverCmd cmd);

    EmployeeVO currentCashier(Long counterId, LocalDate shiftDate, String shiftTime);

    void changeShift(Long shiftId, Long newEmpId, String reason, Long approvalId);
}