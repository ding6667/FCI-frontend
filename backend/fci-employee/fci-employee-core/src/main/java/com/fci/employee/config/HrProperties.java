package com.fci.employee.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 人事（HR）业务参数，前缀 fci.hr（hr-phase2-design.md §4.2）。
 *
 * @author fci
 */
@Data
@Component
@ConfigurationProperties(prefix = "fci.hr")
public class HrProperties {

	/**
	 * 每人每周最大工时（小时），排班周工时校验使用。
	 */
	private int weekMaxHours = 44;

	/**
	 * 允许的最大连续工作天数，超过则禁止排班。
	 */
	private int maxConsecutiveDays = 6;

}