package com.phcanh.returnservice.dto;

import com.phcanh.returnservice.entity.ReturnStatus;
import com.phcanh.returnservice.entity.ReturnType;

import java.util.Map;

/** approvedQuantity: tổng số đôi của các yêu cầu APPROVED (frontend chia cho số đôi đã bán ra tỷ lệ đổi trả). */
public record ReturnStatsResponse(Map<ReturnType, Long> countByType,
                                  Map<ReturnStatus, Long> countByStatus,
                                  long approvedQuantity) {}
