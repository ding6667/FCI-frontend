package com.fci.omp.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "t_review")
@SQLRestriction("is_deleted = 0")
public class Review extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    private Long orderItemId;

    private Long memberId;

    private Long skuId;

    private Long storeId;

    private Integer scoreQuality;

    private Integer scoreDelivery;

    private Integer scoreService;

    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    private String imageJson;

    private String issueType;

    private Long ticketId;

    private String replyContent;

    private LocalDateTime replyTime;

    private Integer visibleFlag;
}