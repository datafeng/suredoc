# 蓝牙网关数据采集SDK

## AC管理或本地蓝牙网关

> 测试步骤

- 1、启动SSE客户端：SseClientStarterTest#testStartSseClient
- 2、拉取手环数据（传输数据空闲超过10秒后自动断开手环连接）：MioBandHandlerTest#pullData
- 3、断开手环连接：MioBandHandlerTest#disconnectMioBand

> 本地网关测试启动参数示例：

```
-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621
```

> AC管理测试启动参数示例：

```
-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621
```

- gatewayUrl：本地网关域名或IP
- acUrl：AC域名或IP
- accessKey：AC API访问KEY
- accessSecret：AC API访问密钥
- gatewayMac：测试网关MAC地址
- miobandMac：测试手环MAC地址

## MQTT协议蓝牙网关

> 测试步骤

- 1、启动MQTT客户端：MqttTest#startMqttClient
- 2、拉取心率带数据：MqttTest#pullMiopodData
- 3、断开心率带连接：MqttTest#disconnectMiopod
