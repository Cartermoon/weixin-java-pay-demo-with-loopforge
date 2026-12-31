package com.github.binarywang.demo.wx.pay.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一支付状态查询响应，屏蔽微信支付 V2/V3 查询接口的返回结构差异。
 *
 * <p>说明：{@code totalAmount} 单位均为分（V2 total_fee / V3 amount.total，保持 SDK 原义不换算）；
 * {@code successTime} 原样透传（V3 为 RFC3339，V2 为 yyyyMMddHHmmss）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UnifiedQueryStatusResponse {
  /** "0" 表示成功；错误时为 "INVALID_PARAM" 或 "PAY_QUERY_FAILED"。 */
  private String code;
  /** "ok" 或可读错误提示（不含敏感信息）。 */
  private String message;
  /** 实际调用的底层 API 版本："v3" / "v2"。 */
  private String apiVersion;
  private String outTradeNo;
  private String transactionId;
  /** 原始交易状态，如 SUCCESS / NOTPAY / CLOSED。 */
  private String tradeState;
  /** 交易状态描述；未知状态时为 "UNKNOWN"。 */
  private String tradeStateDesc;
  /** 是否已支付成功：SUCCESS / REFUND 为 true，其余为 false。 */
  private Boolean paid;
  /** 订单总金额，单位：分。 */
  private Integer totalAmount;
  private String tradeType;
  /** 支付完成时间，原样透传各版本格式。 */
  private String successTime;

  public static UnifiedQueryStatusResponse error(String code, String message) {
    return UnifiedQueryStatusResponse.builder()
      .code(code)
      .message(message)
      .build();
  }
}
