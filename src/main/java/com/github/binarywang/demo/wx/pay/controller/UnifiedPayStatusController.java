package com.github.binarywang.demo.wx.pay.controller;

import com.github.binarywang.demo.wx.pay.dto.UnifiedQueryStatusResponse;
import com.github.binarywang.wxpay.bean.result.WxPayOrderQueryResult;
import com.github.binarywang.wxpay.bean.result.WxPayOrderQueryV3Result;
import com.github.binarywang.wxpay.constant.WxPayConstants;
import com.github.binarywang.wxpay.exception.WxPayException;
import com.github.binarywang.wxpay.service.WxPayService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * 统一支付状态查询入口：屏蔽 V2/V3 版本差异，对外提供单一查询端点与统一响应结构。
 */
@Api("统一支付状态查询")
@RestController
@RequestMapping("/pay")
@AllArgsConstructor
@Slf4j
public class UnifiedPayStatusController {
  private static final String VERSION_V2 = "v2";
  private static final String VERSION_V3 = "v3";
  private static final String CODE_OK = "0";
  private static final String CODE_INVALID_PARAM = "INVALID_PARAM";
  private static final String CODE_PAY_QUERY_FAILED = "PAY_QUERY_FAILED";
  private static final String UNKNOWN_TRADE_STATE_DESC = "UNKNOWN";

  private final WxPayService wxService;

  /**
   * 统一支付状态查询。
   *
   * @param outTradeNo    商户订单号，与 transactionId 二选一
   * @param transactionId 微信支付订单号，与 outTradeNo 同时提供时优先使用
   * @param version       底层 API 版本：v3（默认）或 v2，大小写不敏感
   */
  @ApiOperation(value = "统一支付状态查询", notes = "按 outTradeNo 或 transactionId 查询，version=v3(默认)/v2")
  @ApiImplicitParams({
    @ApiImplicitParam(name = "outTradeNo", value = "商户订单号", dataType = "string", paramType = "query"),
    @ApiImplicitParam(name = "transactionId", value = "微信支付订单号", dataType = "string", paramType = "query"),
    @ApiImplicitParam(name = "version", value = "v3(默认) 或 v2", dataType = "string", paramType = "query")
  })
  @GetMapping("/unified/queryStatus")
  public ResponseEntity<UnifiedQueryStatusResponse> queryStatus(
      @RequestParam(required = false) String outTradeNo,
      @RequestParam(required = false) String transactionId,
      @RequestParam(required = false) String version) {
    String apiVersion = normalizeVersion(version);
    if (apiVersion == null) {
      return badRequest("version 仅支持 v2 或 v3");
    }

    String tid = StringUtils.hasText(transactionId) ? transactionId.trim() : null;
    String otn = tid != null ? null : (StringUtils.hasText(outTradeNo) ? outTradeNo.trim() : null);
    if (tid == null && otn == null) {
      return badRequest("outTradeNo 与 transactionId 至少提供一个");
    }

    try {
      if (VERSION_V3.equals(apiVersion)) {
        WxPayOrderQueryV3Result result = this.wxService.queryOrderV3(tid, otn);
        if (result == null) {
          return queryFailed();
        }
        Integer total = result.getAmount() == null ? null : result.getAmount().getTotal();
        return ResponseEntity.ok(toResponse(VERSION_V3, result.getOutTradeNo(), result.getTransactionId(),
          result.getTradeState(), result.getTradeStateDesc(), total, result.getTradeType(),
          result.getSuccessTime()));
      }
      WxPayOrderQueryResult result = this.wxService.queryOrder(tid, otn);
      if (result == null) {
        return queryFailed();
      }
      return ResponseEntity.ok(toResponse(VERSION_V2, result.getOutTradeNo(), result.getTransactionId(),
        result.getTradeState(), result.getTradeStateDesc(), result.getTotalFee(), result.getTradeType(),
        result.getTimeEnd()));
    } catch (WxPayException e) {
      // WxPayException.getMessage() 可能包含微信原始 XML 报文，禁止回显
      log.warn("统一支付状态查询失败, apiVersion={}", apiVersion);
      return queryFailed();
    }
  }

  private String normalizeVersion(String version) {
    if (!StringUtils.hasText(version)) {
      return VERSION_V3;
    }
    String normalized = version.trim().toLowerCase(Locale.ROOT);
    return (VERSION_V2.equals(normalized) || VERSION_V3.equals(normalized)) ? normalized : null;
  }

  private UnifiedQueryStatusResponse toResponse(String apiVersion, String outTradeNo, String transactionId,
                                                String tradeState, String tradeStateDesc, Integer totalAmount,
                                                String tradeType, String successTime) {
    boolean known = isKnownTradeState(tradeState);
    boolean paid = known && (WxPayConstants.WxpayTradeStatus.SUCCESS.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.REFUND.equals(tradeState));
    return UnifiedQueryStatusResponse.builder()
      .code(CODE_OK)
      .message("ok")
      .apiVersion(apiVersion)
      .outTradeNo(outTradeNo)
      .transactionId(transactionId)
      .tradeState(tradeState)
      .tradeStateDesc(known ? tradeStateDesc : UNKNOWN_TRADE_STATE_DESC)
      .paid(paid)
      .totalAmount(totalAmount)
      .tradeType(tradeType)
      .successTime(successTime)
      .build();
  }

  private boolean isKnownTradeState(String tradeState) {
    return WxPayConstants.WxpayTradeStatus.SUCCESS.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.REFUND.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.NOTPAY.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.CLOSED.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.REVOKED.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.USER_PAYING.equals(tradeState)
      || WxPayConstants.WxpayTradeStatus.PAY_ERROR.equals(tradeState)
      || "ACCEPT".equals(tradeState);
  }

  private ResponseEntity<UnifiedQueryStatusResponse> badRequest(String message) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
      .body(UnifiedQueryStatusResponse.error(CODE_INVALID_PARAM, message));
  }

  private ResponseEntity<UnifiedQueryStatusResponse> queryFailed() {
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
      .body(UnifiedQueryStatusResponse.error(CODE_PAY_QUERY_FAILED, "微信支付查询失败，请稍后重试"));
  }
}
