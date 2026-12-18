package com.fci.employee.dto;

import org.springframework.data.domain.Page;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 统一分页载体，字段口径与前端 current/size/total/records 一致。
 *
 * @param <T> 记录类型
 * @author employee-system
 */
public class PageData<T> implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<T> records;

	private long total;

	private long size;

	private long current;

	private long pages;

	public PageData() {
	}

	public PageData(List<T> records, long total, long size, long current, long pages) {
		this.records = records;
		this.total = total;
		this.size = size;
		this.current = current;
		this.pages = pages;
	}

	/**
	 * 由 Spring Data 分页结果映射为前端分页结构。
	 * @param page 分页结果
	 * @param mapper 实体到视图对象的转换
	 * @param <E> 实体类型
	 * @param <V> 视图对象类型
	 * @return 分页载体
	 */
	public static <E, V> PageData<V> of(Page<E> page, Function<E, V> mapper) {
		List<V> records = new ArrayList<>(page.getNumberOfElements());
		for (E item : page.getContent()) {
			records.add(mapper.apply(item));
		}
		return of(page, records);
	}

	/**
	 * 由 Spring Data 分页结果与已转换的记录列表构造分页载体。
	 * @param page 分页结果
	 * @param records 已映射的记录
	 * @param <E> 实体类型
	 * @param <V> 视图对象类型
	 * @return 分页载体
	 */
	public static <E, V> PageData<V> of(Page<E> page, List<V> records) {
		return new PageData<>(records == null ? new ArrayList<>() : records, page.getTotalElements(),
				page.getSize(), page.getNumber() + 1L, page.getTotalPages());
	}

	public List<T> getRecords() {
		return records;
	}

	public void setRecords(List<T> records) {
		this.records = records;
	}

	public long getTotal() {
		return total;
	}

	public void setTotal(long total) {
		this.total = total;
	}

	public long getSize() {
		return size;
	}

	public void setSize(long size) {
		this.size = size;
	}

	public long getCurrent() {
		return current;
	}

	public void setCurrent(long current) {
		this.current = current;
	}

	public long getPages() {
		return pages;
	}

	public void setPages(long pages) {
		this.pages = pages;
	}

}