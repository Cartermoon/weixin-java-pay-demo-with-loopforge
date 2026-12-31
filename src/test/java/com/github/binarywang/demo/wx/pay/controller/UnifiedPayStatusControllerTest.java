package com.github.binarywang.demo.wx.pay.controller;

import com.github.binarywang.wxpay.bean.result.WxPayOrderQueryResult;
import com.github.binarywang.wxpay.bean.result.WxPayOrderQueryV3Result;
import com.github.binarywang.wxpay.constant.WxPayConstants;
import com.github.binarywang.wxpay.exception.WxPayException;
import com.github.binarywang.wxpay.service.WxPayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 统一支付状态查询接口自动化测试，使用 @MockBean 替换 WxPayService，无需真实商户凭据。
 */
@SpringBootTest
@AutoConfigureMockMvc
class UnifiedPayStatusControllerTest {
  private static final String URL = "/pay/unified/queryStatus";

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private WxPayService wxService;

  @Test
  void swaggerContainsUnifiedEndpoint() throws Exception {
    MvcResult result = mockMvc.perform(get("/v2/api-docs?group=pay"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.paths['/pay/unified/queryStatus'].get").exists())
      .andExpect(jsonPath("$.paths['/pay/unified/queryStatus'].get.parameters[*].name",
        hasItems("outTradeNo", "transactionId", "version")))
      .andReturn();
    assertTrue(result.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("统一支付状态查询"));
  }

  @Test
  void queryV3DefaultSuccess() throws Exception {
    WxPayOrderQueryV3Result result = v3Result(WxPayConstants.WxpayTradeStatus.SUCCESS, "支付成功");
    when(wxService.queryOrderV3(null, "O1")).thenReturn(result);

    mockMvc.perform(get(URL).param("outTradeNo", "O1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.code").value("0"))
      .andExpect(jsonPath("$.apiVersion").value("v3"))
      .andExpect(jsonPath("$.outTradeNo").value("O1"))
      .andExpect(jsonPath("$.transactionId").value("T1"))
      .andExpect(jsonPath("$.tradeState").value("SUCCESS"))
      .andExpect(jsonPath("$.tradeStateDesc").value("支付成功"))
      .andExpect(jsonPath("$.paid").value(true))
      .andExpect(jsonPath("$.totalAmount").value(100))
      .andExpect(jsonPath("$.tradeType").value("JSAPI"))
      .andExpect(jsonPath("$.successTime").value("2026-12-31T03:26:00+08:00"));

    verify(wxService).queryOrderV3(null, "O1");
  }

  @Test
  void queryV2NotPay() throws Exception {
    WxPayOrderQueryResult result = v2Result(WxPayConstants.WxpayTradeStatus.NOTPAY, "未支付");
    when(wxService.queryOrder(null, "O1")).thenReturn(result);

    mockMvc.perform(get(URL).param("outTradeNo", "O1").param("version", "v2"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.code").value("0"))
      .andExpect(jsonPath("$.apiVersion").value("v2"))
      .andExpect(jsonPath("$.outTradeNo").value("O1"))
      .andExpect(jsonPath("$.transactionId").value("T1"))
      .andExpect(jsonPath("$.tradeState").value("NOTPAY"))
      .andExpect(jsonPath("$.paid").value(false))
      .andExpect(jsonPath("$.totalAmount").value(100))
      .andExpect(jsonPath("$.tradeType").value("JSAPI"))
      .andExpect(jsonPath("$.successTime").value("20261231032600"));

    verify(wxService).queryOrder(null, "O1");
  }

  @Test
  void missingBothIds() throws Exception {
    mockMvc.perform(get(URL))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.code").value("INVALID_PARAM"))
      .andExpect(jsonPath("$.message").isString());

    verifyNoInteractions(wxService);
  }

  @Test
  void blankOutTradeNo() throws Exception {
    mockMvc.perform(get(URL).param("outTradeNo", "   "))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.code").value("INVALID_PARAM"));

    verifyNoInteractions(wxService);
  }

  @Test
  void invalidVersion() throws Exception {
    mockMvc.perform(get(URL).param("outTradeNo", "O1").param("version", "invalid"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.code").value("INVALID_PARAM"));

    verifyNoInteractions(wxService);
  }

  @Test
  void transactionIdPriorityV3() throws Exception {
    when(wxService.queryOrderV3("T1", null)).thenReturn(v3Result(WxPayConstants.WxpayTradeStatus.SUCCESS, "支付成功"));

    mockMvc.perform(get(URL).param("transactionId", "T1").param("outTradeNo", "O1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.apiVersion").value("v3"));

    verify(wxService).queryOrderV3("T1", null);
  }

  @Test
  void transactionIdPriorityV2() throws Exception {
    when(wxService.queryOrder("T1", null)).thenReturn(v2Result(WxPayConstants.WxpayTradeStatus.CLOSED, "已关闭"));

    mockMvc.perform(get(URL).param("transactionId", "T1").param("outTradeNo", "O1").param("version", "V2"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.apiVersion").value("v2"))
      .andExpect(jsonPath("$.paid").value(false));

    verify(wxService).queryOrder("T1", null);
  }

  @Test
  void wxPayException() throws Exception {
    when(wxService.queryOrderV3(any(), any())).thenThrow(new WxPayException("SENSITIVE_XML_SIGN_KEY_12345"));

    mockMvc.perform(get(URL).param("outTradeNo", "O1"))
      .andExpect(status().isBadGateway())
      .andExpect(jsonPath("$.code").value("PAY_QUERY_FAILED"))
      .andExpect(jsonPath("$.message").isString())
      .andExpect(content().string(not(containsString("SENSITIVE_XML_SIGN_KEY_12345"))))
      .andExpect(content().string(not(containsString("WxPayException"))));
  }

  @Test
  void unknownTradeState() throws Exception {
    when(wxService.queryOrderV3(null, "O1")).thenReturn(v3Result("SOME_NEW_STATE", "新增状态描述"));

    mockMvc.perform(get(URL).param("outTradeNo", "O1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.tradeState").value("SOME_NEW_STATE"))
      .andExpect(jsonPath("$.tradeStateDesc").value("UNKNOWN"))
      .andExpect(jsonPath("$.paid").value(false));
  }

  @Test
  void refundStateIsPaid() throws Exception {
    when(wxService.queryOrderV3(null, "O1")).thenReturn(v3Result(WxPayConstants.WxpayTradeStatus.REFUND, "转入退款"));

    mockMvc.perform(get(URL).param("outTradeNo", "O1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.tradeState").value("REFUND"))
      .andExpect(jsonPath("$.paid").value(true));
  }

  private WxPayOrderQueryV3Result v3Result(String tradeState, String tradeStateDesc) {
    WxPayOrderQueryV3Result result = new WxPayOrderQueryV3Result();
    result.setOutTradeNo("O1");
    result.setTransactionId("T1");
    result.setTradeState(tradeState);
    result.setTradeStateDesc(tradeStateDesc);
    result.setTradeType("JSAPI");
    result.setSuccessTime("2026-12-31T03:26:00+08:00");
    WxPayOrderQueryV3Result.Amount amount = new WxPayOrderQueryV3Result.Amount();
    amount.setTotal(100);
    result.setAmount(amount);
    return result;
  }

  private WxPayOrderQueryResult v2Result(String tradeState, String tradeStateDesc) {
    WxPayOrderQueryResult result = new WxPayOrderQueryResult();
    result.setOutTradeNo("O1");
    result.setTransactionId("T1");
    result.setTradeState(tradeState);
    result.setTradeStateDesc(tradeStateDesc);
    result.setTradeType("JSAPI");
    result.setTotalFee(100);
    result.setTimeEnd("20261231032600");
    return result;
  }
}
