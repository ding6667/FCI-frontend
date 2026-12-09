package com.fci.employee.job;

import com.fci.employee.service.LeaveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 请假审批回写定时任务（hr-phase2-design.md §4.4）：每 5 分钟扫描待审请假单并回写状态。
 *
 * <p>
 * @EnableScheduling 放在本组件上，避免改动员工服务启动类。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class LeaveApprovalSyncJob {

	private final LeaveService leaveService;

	@Scheduled(fixedDelay = 300_000L, initialDelay = 300_000L)
	public void syncLeaveApproval() {
		try {
			int changed = leaveService.syncApproval();
			if (changed > 0) {
				log.info("请假审批回写完成，流转 {} 单", changed);
			}
		}
		catch (Exception ex) {
			log.error("请假审批回写失败", ex);
		}
	}

}