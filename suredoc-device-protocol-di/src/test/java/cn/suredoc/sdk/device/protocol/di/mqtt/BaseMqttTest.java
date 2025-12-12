package cn.suredoc.sdk.device.protocol.di.mqtt;

import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.SSLSocketFactory;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.common.MqttMessage;

import com.alibaba.fastjson.JSONObject;

import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.base.utils.UUIDUtils;
import cn.suredoc.sdk.device.protocol.di.client.DIClient;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.GatewayMqttMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BaseMqttTest {
	// 网关MAC地址：示例：CC1BE0E318B0
	protected String gatewayMac = System.getProperty("gatewayMac");
	// Mio手环MAC，示例：C32905020621
	protected String miobandMac = System.getProperty("miobandMac");
	// 跳绳MAC，示例：FCA000000001
	protected String ropeMac = System.getProperty("ropeMac");
	// MioPOD心率带MAC，示例：FE758196D608
	protected String miopodMac = System.getProperty("miopodMac");
	// HW805心率带MAC，示例：C587C9CF1B25
	protected String hw805Mac = System.getProperty("hw805Mac");

	// CA证书路径，示例：truststore.jks
	protected String caTruststoreFilePath = System.getProperty("caTruststoreFilePath");
	// 客户端证书路径，示例：app.p12
	protected String p12CertPath = System.getProperty("p12CertPath");
	// CA证书密码，示例：123456
	protected String truststorePassword = System.getProperty("truststorePassword");
	// 客户端证书密码，示例：123456
	protected String certPassword = System.getProperty("certPassword");
	// MQTT服务器地址，示例：ssl://mqtt.dev.cn:8883
	protected String mqttBrokerUrl = System.getProperty("mqttBrokerUrl");
	// MQTT用户名，示例：app
	protected String mqttUserName = System.getProperty("mqttUserName");
	// MQTT密码，示例：123456
	protected String mqttPassword = System.getProperty("mqttPassword");

	protected MqttAsyncClient client;

	public void startMqtt(MqttCallback mqttCallback) {
		try {
			SSLSocketFactory socketFactory = null;
			if (StringUtils.isNoneBlank(caTruststoreFilePath, p12CertPath, truststorePassword, certPassword)) {
				socketFactory = MqttUtils.getSocketFactory(caTruststoreFilePath, p12CertPath, truststorePassword,
						certPassword);
			}
			if (StringUtils.isEmpty(mqttBrokerUrl)) {
				return;
			}
			MqttClientFactory mqttClientFactory = new MqttClientFactory();
			MqttClientConfig clientConfig = new MqttClientConfig();
			clientConfig.setBrokerUrl(mqttBrokerUrl);
			clientConfig.setSocketFactory(socketFactory);
			clientConfig.setClientId("test-" + System.currentTimeMillis());
			clientConfig.setUserName(mqttUserName);
			clientConfig.setPassword(mqttPassword);
			if (mqttCallback != null) {
				clientConfig.setMqttCallback(mqttCallback);
			}
			client = mqttClientFactory.newClient(clientConfig);

		} catch (Exception e) {
			e.printStackTrace();
			log.warn(e.getMessage());
		}
	}

	/**
	 * 连接蓝牙设备
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        蓝牙设备MAC
	 * @param options
	 */
	public boolean connectBleDevice(String gatewayMac, String mac, Map<String, Object> options) {
		return publishApiAction(gatewayMac, "/gap/nodes/" + MacUtils.convertMac(mac) + "/connection", "POST", options);
	}

	/**
	 * API请求
	 * 
	 * @param gatewayMac
	 * @param url
	 * @param method
	 * @param body
	 * @return
	 */
	protected boolean publishApiAction(String gatewayMac, String url, String method, Object body) {
		JSONObject jsonData = new JSONObject();
		jsonData.put("url", url);
		if (!StringUtils.isEmpty(method)) {
			jsonData.put("method", method);
		}
		if (body != null) {
			jsonData.put("body", body);
		}
		return publishApiAction(gatewayMac, jsonData);
	}

	/**
	 * API请求
	 * 
	 * @param gatewayMac
	 * @param data
	 * @return
	 */
	protected boolean publishApiAction(String gatewayMac, Object data) {
		GatewayMqttMessage mqttMessage = new GatewayMqttMessage();
		mqttMessage.setGateway(MacUtils.convertMac(gatewayMac));
		mqttMessage.setAction("api");
		mqttMessage.setId(UUIDUtils.uuid());
		mqttMessage.setData(data);
		mqttMessage.setTimestamp(System.currentTimeMillis());
		log.info("publish api :" + JsonUtils.toJson(mqttMessage));
		try {
			client.publish("down/" + MacUtils.convertMac(gatewayMac) + "/api",
					new MqttMessage(JsonUtils.toJson(mqttMessage).getBytes("UTF-8")));
		} catch (Exception e) {
			log.warn(e.getMessage());
			return false;
		}
		return true;
	}

	/**
	 * 打开已连接的蓝牙设备数据通知
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @return
	 */
	public boolean openNotify(String gatewayMac, String mac, int handle) {
		return writeHex(gatewayMac, mac, handle, DIClient.OPEN_NOTIFY_VALUE);
	}

	/**
	 * 打开已连接的蓝牙设备数据通知
	 * 
	 * @param gatewayMac         基站MAC
	 * @param mac                蓝牙设备MAC
	 * @param serviceUuid        写入数据的服务UUID
	 * @param characteristicUuid 写入数据的特征UUID关联
	 * @return
	 */
	public boolean openNotify(String gatewayMac, String mac, String serviceUuid, String characteristicUuid) {
		return writeHex(gatewayMac, mac, serviceUuid, characteristicUuid, DIClient.OPEN_NOTIFY_VALUE, false);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的蓝牙设备
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @param hex        要下发的十六进制数据
	 * @return
	 */
	public boolean writeHex(String gatewayMac, String mac, int handle, String hex) {
		return writeHex(gatewayMac, mac, handle, hex, false);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的蓝牙设备
	 * 
	 * @param gatewayMac         基站MAC
	 * @param mac                蓝牙设备MAC
	 * @param serviceUuid        写入数据的服务UUID
	 * @param characteristicUuid 写入数据的特征UUID关联
	 * @param hex                要下发的十六进制数据
	 * @param noResponse         不需要设备响应
	 * @return
	 */
	public boolean writeHex(String gatewayMac, String mac, String serviceUuid, String characteristicUuid, String hex,
			boolean noResponse) {
		return publishApiAction(gatewayMac, "/gatt/nodes/" + MacUtils.convertMac(mac) + "/services/" + serviceUuid
				+ "/characteristics/" + characteristicUuid + "/value/" + hex + "?noresponse=" + (noResponse ? 1 : 0),
				"GET");
	}

	/**
	 * 通过基站下发十六进制数据给已连接的蓝牙设备
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @param hex        要下发的十六进制数据
	 * @param noResponse 不需要设备响应
	 * @return
	 */
	public boolean writeHex(String gatewayMac, String mac, int handle, String hex, boolean noResponse) {
		return publishApiAction(gatewayMac, "/gatt/nodes/" + MacUtils.convertMac(mac) + "/handle/" + handle + "/value/"
				+ hex + "?noresponse=" + (noResponse ? 1 : 0), "GET");
	}

	/**
	 * 通过基站读取已连接的蓝牙设备指定特征的值
	 * 
	 * @param gatewayMac         基站MAC
	 * @param mac                蓝牙设备MAC
	 * @param serviceUuid        要读取数据的服务UUID
	 * @param characteristicUuid 要读取数据的特征UUID
	 * @return
	 */
	public boolean readValue(String gatewayMac, String mac, String serviceUuid, String characteristicUuid) {
		return publishApiAction(gatewayMac, "/gatt/nodes/" + MacUtils.convertMac(mac) + "/services/" + serviceUuid
				+ "/characteristics/" + characteristicUuid + "/value", "GET");
	}

	/**
	 * API请求
	 * 
	 * @param gatewayMac
	 * @param url
	 * @param method
	 * @return
	 */
	protected boolean publishApiAction(String gatewayMac, String url, String method) {
		return publishApiAction(gatewayMac, url, method, null);
	}

	/**
	 * 断开蓝牙设备连接
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        蓝牙设备MAC
	 */
	public boolean disconnectBleDevice(String gatewayMac, String mac) {
		return publishApiAction(gatewayMac, "/gap/nodes/" + MacUtils.convertMac(mac) + "/connection", "DELETE");
	}

	/**
	 * 心跳响应
	 * 
	 * @param gatewayMac
	 * @param id
	 * @return
	 */
	public boolean publishHeartBeatReplyAction(String gatewayMac, String id) {
		GatewayMqttMessage mqttMessage = new GatewayMqttMessage();
		mqttMessage.setGateway(MacUtils.convertMac(gatewayMac));
		mqttMessage.setAction("heartbeat_reply");
		mqttMessage.setId(id);
		mqttMessage.setData(new JSONObject());
		mqttMessage.setTimestamp(System.currentTimeMillis());
		try {
			client.publish("down/" + MacUtils.convertMac(gatewayMac) + "/heartbeat_reply",
					new MqttMessage(JsonUtils.toJson(mqttMessage).getBytes("UTF-8")));
		} catch (Exception e) {
			log.warn(e.getMessage());
			return false;
		}
		return true;
	}

	/**
	 * 连接hw805
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        MAC
	 */
	public boolean connectHW805(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "random");
		return connectBleDevice(gatewayMac, mac, options);
	}
	
	/**
	 * 打开已连接的蓝牙设备数据通知(需ACK)
	 * 
	 * @param gatewayMac         基站MAC
	 * @param mac                蓝牙设备MAC
	 * @param serviceUuid        写入数据的服务UUID
	 * @param characteristicUuid 写入数据的特征UUID关联
	 * @return
	 */
	public boolean openIndication(String gatewayMac, String mac, String serviceUuid, String characteristicUuid) {
		return writeHex(gatewayMac, mac, serviceUuid, characteristicUuid, DIClient.OPEN_INDICATION_VALUE, false);
	}

}
