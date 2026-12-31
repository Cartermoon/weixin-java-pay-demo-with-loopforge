[![码云Gitee](https://gitee.com/binary/weixin-java-pay-demo/badge/star.svg?theme=blue)](https://gitee.com/binary/weixin-java-pay-demo)
[![Github](http://github-svg-buttons.herokuapp.com/star.svg?user=binarywang&repo=weixin-java-pay-demo&style=flat&background=1081C1)](https://github.com/binarywang/weixin-java-pay-demo)
[![Build Status](https://travis-ci.org/binarywang/weixin-java-pay-demo.svg?branch=master)](https://travis-ci.org/binarywang/weixin-java-pay-demo)
-----------------------

#### 本 Demo 基于 `WxJava` 和 `Spring Boot` 构建，演示微信支付后端接口使用方法。


<table align="center" cellspacing="0" cellpadding="0">
  <tbody>
    <tr>
			<td align="left" valign="middle">
        <a href="http://mp.weixin.qq.com/mp/homepage?__biz=MzI3MzAwMzk4OA==&hid=1&sn=f31af3bf562b116b061c9ab4edf70b61&scene=18#wechat_redirect" target="_blank">
				  <img height="120" src="https://gitee.com/binary/weixin-java-tools/raw/develop/images/qrcodes/mp.png">
        </a>
			</td>
			<td align="center" valign="middle">
				<a href="https://promotion.aliyun.com/ntms/act/qwbk.html?userCode=7makzf5h" target="_blank">
					<img height="120" src="https://gitee.com/binary/weixin-java-tools/raw/develop/images/banners/aliyun.jpg">
				</a>
			</td>
		</tr>
	</tbody>
</table>

## 使用步骤：
1. 新手遇到问题，请务必先阅读[【开发文档首页】](https://github.com/Wechat-Group/WxJava/wiki)的常见问题部分，可以少走很多弯路，节省不少时间。
1. 如有问题，请到此处提问：https://github.com/binarywang/weixin-java-pay-demo/issues
1. 配置：复制`/src/main/resources/application.yml.template`或者修改其扩展名生成application.yml文件，并根据自己需要填写相关配置，其中支付相关参数含义请参考WxPayProperties类中的注释（需要注意的是：yml文件内的属性冒号后面的文字之前需要加空格，可参考已有配置，否则属性会设置不成功）；	
1. 其中各参数的含义请参考 /src/main/java/com/github/binarywang/demo/wxpay/config/WxPayProperties.java 文件里的注释；
1. 需要特别注意的，是sub开头的两个参数属于服务商模式使用的，如果是普通模式，请不要配置这两个参数，最好从配置文件中移除相关项；
1. 查看`WxPayController`类代码，根据自己需要修改调整相关实现；
1. 运行Java程序：`WxPayDemoApplication`；
1. 打开网页浏览器，输入想要访问的地址，比如`http://localhost:8080/pay/closeOrder/123`查看效果。
1. 还可以访问 http://localhost:8080/swagger-ui.html 来查看所有可用接口，并进行在线调试；
1. 更多接口使用说明，请参考 [wiki 文档](https://github.com/Wechat-Group/weixin-java-tools/wiki/%E5%BE%AE%E4%BF%A1%E6%94%AF%E4%BB%98)
## 多商户：
- 请切换分支`multiple`来查看多商户的示例代码。

## 统一支付状态查询：
提供一个统一入口查询微信支付订单状态，屏蔽 V2/V3 返回结构差异，便于快速测试。

- 路径：`GET /pay/unified/queryStatus`（自动纳入 Swagger `pay` 分组：`http://localhost:8080/swagger-ui.html`）
- 参数：
  - `outTradeNo`：商户订单号，与 `transactionId` 二选一；
  - `transactionId`：微信支付订单号，两者同时提供时优先使用；
  - `version`：可选，`v3`（默认）或 `v2`，大小写不敏感。
- 示例：
```bash
curl "http://localhost:8080/pay/unified/queryStatus?outTradeNo=TEST001&version=v3"
curl "http://localhost:8080/pay/unified/queryStatus?transactionId=4200000000000000000000000000&version=v2"
```
- 返回：`code=0` 为查询成功，`paid` 表示是否已支付成功（SUCCESS/REFUND 为 true），`tradeState` 为原始交易状态；`totalAmount` 单位为分，V2/V3 均保持 SDK 原义不换算，`successTime` 原样透传（V3 为 RFC3339，V2 为 `yyyyMMddHHmmss`）。参数非法返回 `400 INVALID_PARAM`，微信支付查询异常返回 `502 PAY_QUERY_FAILED`。
- 测试：`mvn test` 运行 MockMvc 自动化测试（使用 `@MockBean WxPayService`，无需真实商户凭据）；`mvn clean package -Dmaven.test.skip=true` 保持原 CI 构建方式。
