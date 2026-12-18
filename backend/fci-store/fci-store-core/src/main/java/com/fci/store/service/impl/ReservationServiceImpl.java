package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.ReservationQuery;
import com.fci.store.dto.ReservationSaveCmd;
import com.fci.store.dto.ReservationVO;
import com.fci.store.dto.ReservationVerifyCmd;
import com.fci.store.entity.Reservation;
import com.fci.store.entity.Store;
import com.fci.store.repository.ReservationRepository;
import com.fci.store.service.ReservationService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final ReservationRepository reservationRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReservationSaveCmd cmd) {
        BigDecimal total = nz(cmd.getTotalAmount());
        BigDecimal deposit = nz(cmd.getDepositAmount());
        if (deposit.compareTo(total) > 0) {
            throw new BizException("STORE_005", "定金超过预估总额");
        }
        if (cmd.getPickupDeadline() == null || !cmd.getPickupDeadline().isAfter(LocalDateTime.now())) {
            throw new BizException("STORE_006", "自提截止时间非法");
        }

        Reservation reservation = new Reservation();
        String bookNo = generateBookNo();
        if (reservationRepository.existsByBookNo(bookNo)) {
            bookNo = generateBookNo();
        }
        reservation.setBookNo(bookNo);
        reservation.setStore(entityManager.getReference(Store.class, cmd.getStoreId()));
        reservation.setMemberId(cmd.getMemberId());
        reservation.setSkuId(cmd.getSkuId());
        reservation.setBatchId(cmd.getBatchId());
        reservation.setReserveQty(nz(cmd.getReserveQty()));
        reservation.setTotalAmount(total);
        reservation.setDepositAmount(deposit);
        reservation.setBalanceAmount(total.subtract(deposit));
        reservation.setPickupDeadline(cmd.getPickupDeadline());
        reservation.setPickupCode(generatePickupCode());
        reservation.setStatus(cmd.getStatus() == null ? 0 : cmd.getStatus());

        try {
            return reservationRepository.saveAndFlush(reservation).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BizException("STORE_011", "预订单号冲突，请重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void verify(Long id, ReservationVerifyCmd cmd) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_008", "预订不存在或状态不允许"));
        if (!Integer.valueOf(2).equals(reservation.getStatus())) {
            throw new BizException("STORE_008", "预订不存在或状态不允许");
        }
        reservation.setStatus(3);
        reservation.setOrderId(cmd.getOrderId());
        reservationRepository.save(reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_008", "预订不存在或状态不允许"));
        Integer status = reservation.getStatus();
        if (status == null || (status != 1 && status != 2)) {
            throw new BizException("STORE_008", "预订不存在或状态不允许");
        }
        if (reservation.getPickupDeadline() == null
                || reservation.getPickupDeadline().isAfter(LocalDateTime.now())) {
            throw new BizException("STORE_008", "未超过自提截止时间，不允许超时取消");
        }
        reservation.setStatus(4);
        reservationRepository.save(reservation);
    }

    @Override
    public PageResult<ReservationVO> page(ReservationQuery query) {
        Page<Reservation> page = reservationRepository.search(
                query.getStoreId(), query.getMemberId(), query.getStatus(), query.toPageable());
        List<ReservationVO> records = page.getContent().stream()
                .map(ReservationServiceImpl::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
    }

    private static String generateBookNo() {
        return "B" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%02d", ThreadLocalRandom.current().nextInt(100));
    }

    private static String generatePickupCode() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static ReservationVO toVO(Reservation reservation) {
        ReservationVO vo = new ReservationVO();
        vo.setId(reservation.getId());
        vo.setBookNo(reservation.getBookNo());
        vo.setStoreId(reservation.getStore() == null ? null : reservation.getStore().getId());
        vo.setMemberId(reservation.getMemberId());
        vo.setSkuId(reservation.getSkuId());
        vo.setBatchId(reservation.getBatchId());
        vo.setReserveQty(reservation.getReserveQty());
        vo.setTotalAmount(reservation.getTotalAmount());
        vo.setDepositAmount(reservation.getDepositAmount());
        vo.setBalanceAmount(reservation.getBalanceAmount());
        vo.setPickupDeadline(reservation.getPickupDeadline());
        vo.setPickupCode(reservation.getPickupCode());
        vo.setOrderId(reservation.getOrderId());
        vo.setStatus(reservation.getStatus());
        vo.setCreateTime(reservation.getCreateTime());
        vo.setUpdateTime(reservation.getUpdateTime());
        return vo;
    }
}