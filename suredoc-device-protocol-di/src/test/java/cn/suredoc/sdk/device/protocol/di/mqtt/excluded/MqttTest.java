package cn.suredoc.sdk.device.protocol.di.mqtt.excluded;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javax.net.ssl.SSLSocketFactory;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.MqttSubscription;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.jupiter.api.Test;

import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.broadcast.DeviceProtocolUtils;
import cn.suredoc.sdk.device.protocol.broadcast.dto.BleRecordDto;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent.ConnectionState;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.DeviceConnectionState;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.DeviceNotificationEvent;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.GatewayMqttMessage;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttClientConfig;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttClientFactory;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttUtils;
import cn.suredoc.sdk.device.protocol.di.mqtt.handler.MiopodHandler;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MqttTest extends BaseMqttTest {
	MqttAsyncClient client;
	MiopodHandler miopodHandler = new MiopodHandler();

	/**
	 * 启动MQTT客户端，监听蓝牙网关上传的MQTT数据<br>
	 * JDK11+<br>
	 * 启动参数示例：<code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8</code>
	 * 
	 * @throws Exception
	 */
	@Test
	public void startMqttClient() throws Exception {
		SSLSocketFactory socketFactory = null;
		if (StringUtils.isNoneBlank(caTruststoreFilePath, p12CertPath, truststorePassword, certPassword)) {
			socketFactory = MqttUtils.getSocketFactory(caTruststoreFilePath, p12CertPath, truststorePassword,
					certPassword);
		}
		MqttClientFactory mqttClientFactory = new MqttClientFactory();
		MqttClientConfig clientConfig = new MqttClientConfig();
		clientConfig.setBrokerUrl(mqttBrokerUrl);
		clientConfig.setSocketFactory(socketFactory);
		clientConfig.setClientId("test-" + System.currentTimeMillis());
		clientConfig.setUserName(mqttUserName);
		clientConfig.setPassword(mqttPassword);
		clientConfig.setMqttCallback(new MyMqttCallback());
		client = mqttClientFactory.newClient(clientConfig);

		while (true) {
			Thread.sleep(1000);
//			System.out.println(client.isConnected());
		}
	}
	
	/**
	 * <b>发起拉取心率带数据指令</b><br>
	 * JDK11+<br>
	 * 启动参数示例：
	 * <code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8 -DmiopodMac=F50B338CDAB1</code>
	 */
	@Test
	public void pullMiopodData() throws Exception {
		if (StringUtils.isAnyEmpty(gatewayMac, miopodMac)) {
			throw new IllegalArgumentException("gatewayMac and miopodMac is required.");
		}
		// 连接心率带，异步
		boolean connected = miopodHandler.connectMioPOD(gatewayMac, miopodMac);
		if (!connected) {
			return;
		}
		// 休眠一会，等待连接完成
		Thread.sleep(3000);

		// 订阅通知 响应数据handle=51
		boolean success = false;
		// 异步
		success = miopodHandler.openNotify(gatewayMac, miopodMac, MioPODCmd.GET_OPEN_NOTIFY_WRITE_HANDLE);
		assertTrue(success);

		int sid = 3;

		// GET 配对 ，响应数据handle=51
//		success = diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.pair(sid));
//		assertTrue(success);
//		System.out.println("按一下MIOPOD按键~");
		// 按一下MIOPOD
		Thread.sleep(10000);

		// GET 验证 ，响应数据handle=51
		success = miopodHandler.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.identification(sid));
		assertTrue(success);

		// GET 获取设备信息 ，响应数据handle=51
		success = miopodHandler.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.getDeviceInfo(sid));
		assertTrue(success);

		// 订阅通知，响应数据handle=56
		success = miopodHandler.openNotify(gatewayMac, miopodMac, MioPODCmd.POST_OPEN_NOTIFY_WRITE_HANDLE);
		System.out.println("POST_OPEN_NOTIFY:" + success);
		assertTrue(success);
		// POST 同步信息，响应数据handle=56
		List<BlobData> syncInfo = MioPODCmd.syncInfo(sid);
		for (BlobData cmd : syncInfo) {
			success = miopodHandler.writeHex(gatewayMac, miopodMac, MioPODCmd.POST_WRITE_HANDLE, cmd.toHex());
			assertTrue(success);
		}
		// 订阅通知
		// 订阅设备PUSH的数据，响应数据handle=61
		success = miopodHandler.openNotify(gatewayMac, miopodMac, MioPODCmd.PUSH_OPEN_NOTIFY_WRITE_HANDLE);
		System.out.println("PUSH_OPEN_NOTIFY:" + success);

		// POST 震动提醒设置，响应数据handle=56
//		List<BlobData> shakeSetting = MioPODCmd.shakeSetting(sid, false);
//		for (BlobData cmd : shakeSetting) {
//			this.writeHex(gatewayMac, miopodMac, MioPODCmd.POST_WRITE_HANDLE, cmd.toHex());
//		}
	}

	/**
	 * <b>断开连接</b><br>
	 * JDK11+<br>
	 * 启动参数示例：
	 * <code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8 -DmiopodMac=F50B338CDAB1</code>
	 */
	@Test
	public void disconnectMiopod() throws Exception {
		if (StringUtils.isAnyEmpty(gatewayMac, miopodMac)) {
			throw new IllegalArgumentException("gatewayMac and miopodMac is required.");
		}
		// 断开连接
		miopodHandler.disconnectBleDevice(gatewayMac, miopodMac);
	}

	public class MyMqttCallback implements MqttCallback {

		@Override
		public void disconnected(MqttDisconnectResponse disconnectResponse) {

		}

		@Override
		public void mqttErrorOccurred(MqttException exception) {

		}

		@Override
		public void messageArrived(String topic, MqttMessage message) throws Exception {
			String msg = new String(message.getPayload());
			log.info(msg);

			GatewayMqttMessage gatewayMqttMessage = GatewayMqttMessage.parseFromJsonString(msg);
			if (gatewayMqttMessage == null) {
				return;
			}
			if (StringUtils.isEmpty(gatewayMqttMessage.getGateway())) {
				return;
			}
			String gatewayMac = gatewayMqttMessage.getGateway().replaceAll(":", "");
			String action = gatewayMqttMessage.getAction();
			if (StringUtils.isEmpty(action)) {
				return;
			}
			switch (action) {
			case "data.scan": {
				// BLE扫描数据
				BleRecordDto bleRecord = DeviceProtocolUtils.parseBleData(msg);
				log.info("received mqtt msg:" + msg + ",解析后的数据：" + JsonUtils.toJson(bleRecord));

				break;
			}
			case "data.notification": {
				// BLE通知数据
				@SuppressWarnings("unchecked")
				List<DeviceNotificationEvent> notificationStateList = (List<DeviceNotificationEvent>) gatewayMqttMessage
						.getData();
				if (CollectionUtils.isEmpty(notificationStateList)) {
					break;
				}
				for (DeviceNotificationEvent notificationState : notificationStateList) {
					if (notificationState == null || StringUtils.isEmpty(notificationState.getValue())) {
						continue;
					}
					String mac = notificationState.getId().replaceAll(":", "");
					int handle = notificationState.getHandle();
					String value = notificationState.getValue();
					if (StringUtils.equals(notificationState.getDataType(), "notification")) {
						try {
							// mioPOD PUSH或响应的数据
							if (handle == MioPODCmd.PUSH_NOTIFY_HANDLE || handle == MioPODCmd.GET_NOTIFY_HANDLE) {
								miopodHandler.handleMioPodPushOrGetNotifyData(gatewayMac, mac, value);
							} else if (handle == MioPODCmd.POST_NOTIFY_HANDLE) {
								miopodHandler.handleMioPodPostNotifyData(gatewayMac, mac, value);
							}
						} catch (Exception e) {
							log.warn(JsonUtils.toJson(e));
						}
					}
				}
				break;
			}
			case "data.connection_state": {
				// BLE连接状态事件
				@SuppressWarnings("unchecked")
				List<DeviceConnectionState> connectionStateList = (List<DeviceConnectionState>) gatewayMqttMessage
						.getData();
				if (CollectionUtils.isEmpty(connectionStateList)) {
					break;
				}
				for (DeviceConnectionState connectionState : connectionStateList) {
					if (connectionState == null || StringUtils.isEmpty(connectionState.getHandle())) {
						continue;
					}
					String mac = connectionState.getHandle().replaceAll(":", "");
					DeviceConnectionStateEvent connectionStateEvent = new DeviceConnectionStateEvent();
					connectionStateEvent.setTimestamp(System.currentTimeMillis());
					connectionStateEvent.setGatewayMac(gatewayMac);
					connectionStateEvent.setMac(mac);
					connectionStateEvent.setState("connected".equalsIgnoreCase(connectionState.getConnectionState())
							? ConnectionState.CONNECTED
							: ConnectionState.DISCONNECTED);
				}
				break;
			}
			case "api_reply":
				// API响应 TODO
				break;
			case "heartbeat": {
				// 心跳请求
				miopodHandler.publishHeartBeatReplyAction(gatewayMqttMessage.getGateway(), gatewayMqttMessage.getId());
				break;
			}
			default:
				break;
			}

		}

		@Override
		public void deliveryComplete(IMqttToken token) {

		}

		@Override
		public void connectComplete(boolean reconnect, String serverURI) {
			try {
				log.info("订阅主题");
				// 多节点部署采用共享订阅
				String topicPrefix = "$share/" + "share-group" + "/";
				if (!StringUtils.isEmpty(gatewayMac)) {
					// 订阅指定网关数据
					client.subscribe(
							new MqttSubscription(topicPrefix + "up/" + MacUtils.convertMac(gatewayMac) + "/#", 0));
				} else {
					// 订阅所有网关数据
					client.subscribe(new MqttSubscription(topicPrefix + "up/#", 0));
				}
			} catch (MqttException e) {
				e.printStackTrace();
			}
		}

		@Override
		public void authPacketArrived(int reasonCode, MqttProperties properties) {

		}

	}

}
