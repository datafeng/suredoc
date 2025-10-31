package cn.suredoc.sdk.device.protocol.di.mqtt.excluded;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.MqttSubscription;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.jupiter.api.Test;

import cn.hutool.core.util.ByteUtil;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.broadcast.DeviceProtocolUtils;
import cn.suredoc.sdk.device.protocol.broadcast.dto.BleRecordDto;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData.AckType;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData.AppLayerKeyValueData;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.SimpleCmd;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.constants.CommonUUID;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent.ConnectionState;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.ApiReplyData;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.ApiReplyData.ApiReplyBody;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.DeviceConnectionState;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.DeviceNotificationEvent;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.GatewayMqttMessage;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import cn.suredoc.sdk.device.protocol.di.mqtt.handler.HW805Handler;
import cn.suredoc.sdk.device.protocol.di.mqtt.handler.MiopodHandler;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MqttTest extends BaseMqttTest {
	MiopodHandler miopodHandler = new MiopodHandler();
	HW805Handler hw805Handler = new HW805Handler();

	/**
	 * 启动MQTT客户端，监听蓝牙网关上传的MQTT数据<br>
	 * JDK11+<br>
	 * 启动参数示例：<code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8</code>
	 * 
	 * @throws Exception
	 */
	@Test
	public void startMqttClient() throws Exception {
		super.startMqtt(new MyMqttCallback());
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
		success = miopodHandler.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE,
				MioPODCmd.identification(sid));
		assertTrue(success);

		// GET 获取设备信息 ，响应数据handle=51
		success = miopodHandler.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE,
				MioPODCmd.getDeviceInfo(sid));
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
	 * <b>获取心率带电量</b><br>
	 * JDK11+<br>
	 * 启动参数示例：
	 * <code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8 -DmiopodMac=F50B338CDAB1</code>
	 */
	@Test
	public void getMiopodBatteryLevel() throws Exception {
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
		success = miopodHandler.readValue(gatewayMac, miopodMac, CommonUUID.BATTERY_LEVEL_SERVICE_UUID,
				CommonUUID.BATTERY_LEVEL_CHARACTERISTIC_UUID);
		assertTrue(success);
		Thread.sleep(3000);
	}

	/**
	 * <b>发起拉取HW805心率带数据指令</b><br>
	 * JDK11+<br>
	 * 启动参数示例：
	 * <code>-DcaTruststoreFilePath=truststore.jks -Dp12CertPath=app.p12 -DtruststorePassword=123456 -DcertPassword=123456 -DmqttBrokerUrl=ssl://mqtt.dev.cn:8883 -DmqttUserName=app -DmqttPassword=123456 -DgatewayMac=CC1BE0E314A8 -Dhw805Mac=C587C9CF1B25</code>
	 */
	@Test
	public void pullHW805Data() throws Exception {
		if (StringUtils.isAnyEmpty(gatewayMac, hw805Mac)) {
			throw new IllegalArgumentException("gatewayMac and hw805Mac is required.");
		}
		// 连接心率带，异步
		boolean connected = hw805Handler.connectHW805(gatewayMac, hw805Mac);
		if (!connected) {
			return;
		}
		// 休眠一会，等待连接完成
		Thread.sleep(10000);

		// 订阅通知
		boolean success = false;
		// 订阅主协议数据
		success = hw805Handler.openNotify(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
				HW805BandCmd.MAIN_NOTIFY_CHARACTERISTIC_UUID);
		assertTrue(success);

		Thread.sleep(3000);

		// 订阅简单协议数据
		success = hw805Handler.openNotify(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
				HW805BandCmd.SIMPLE_NOTIFY_CHARACTERISTIC_UUID);
		assertTrue(success);
		// 订阅心率实时数据
		success = hw805Handler.openNotify(gatewayMac, hw805Mac, HW805BandCmd.HEART_RATE_SERVICE_UUID,
				HW805BandCmd.HEART_RATE_NOTIFY_CHARACTERISTIC_UUID);
		assertTrue(success);

		Thread.sleep(3000);

		int seq = 1;
		// TODO set utc
		AppLayerData appLayerData = new AppLayerData();
		appLayerData.setCmd(0x01);
		appLayerData.setSeq(seq++);
		appLayerData.setVersion(1);
		List<AppLayerKeyValueData> payload = new ArrayList<HW805BandCmd.AppLayerData.AppLayerKeyValueData>();
		AppLayerKeyValueData keyValueData = new AppLayerKeyValueData();
		keyValueData.setKey(0x08);
		keyValueData.setKeyValue(ByteUtil.intToBytes((int) (System.currentTimeMillis() / 1000), ByteOrder.BIG_ENDIAN));
		keyValueData.setKeyLength(4);
		keyValueData.setAckType(AckType.CONFIRM_ACK);
		payload.add(keyValueData);
		appLayerData.setPayload(payload);
		List<TransportLayerData> transportLayerDataList = appLayerData.toTransportLayerData();
		// ff000f000101100801045f33f237e8
		// ff000f0001011008010468aea7301a
		for (TransportLayerData transportLayerData : transportLayerDataList) {
//			String hex = transportLayerData.toHex();
//			log.info("write data:" + hex);
//			success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
//					HW805BandCmd.MAIN_WRITE_CHARACTERISTIC_UUID, hex, true);
//			assertTrue(success);
		}
		// 拉取数据
		appLayerData = new AppLayerData();
		appLayerData.setCmd(0x04);
		appLayerData.setSeq(seq++);
		appLayerData.setVersion(1);
		payload = new ArrayList<HW805BandCmd.AppLayerData.AppLayerKeyValueData>();
		keyValueData = new AppLayerKeyValueData();
		keyValueData.setKey(0x00);
		keyValueData.setAckType(AckType.DATA_ACK);
		payload.add(keyValueData);
		appLayerData.setPayload(payload);
		transportLayerDataList = appLayerData.toTransportLayerData();
//		for (TransportLayerData transportLayerData : transportLayerDataList) {
//			String hex = transportLayerData.toHex();
//			log.info("write data:" + hex);
//			success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
//					HW805BandCmd.MAIN_WRITE_CHARACTERISTIC_UUID, hex, true);
//			assertTrue(success);
//		}

		// 获取心率警报值
		SimpleCmd simpleCmd = new SimpleCmd();
		simpleCmd.setCmd(0x0a);
		String hex = simpleCmd.toHex();
		log.info("获取心率警报值 hex:" + hex);
		success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
				HW805BandCmd.SIMPLE_WRITE_CHARACTERISTIC_UUID, hex, true);
		assertTrue(success);
		Thread.sleep(10000);

		// 设置血氧测量模式开关
//		simpleCmd = new SimpleCmd();
//		simpleCmd.setCmd(0x20);
//		BloodOxygenSettingRequest bloodOxygenSettingRequest = new BloodOxygenSettingRequest();
//		bloodOxygenSettingRequest.setSeconds(60);
//		bloodOxygenSettingRequest.setOn(true);
//		simpleCmd.setPayloadObject(bloodOxygenSettingRequest);
//		hex = simpleCmd.toHex();
//		log.info("设置血氧测量模式开关 hex:" + hex);
//		success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
//				HW805BandCmd.SIMPLE_WRITE_CHARACTERISTIC_UUID, hex, true);
//		assertTrue(success);
//		Thread.sleep(10000);
//
//		// 获取血氧测量模式开关状态
//		simpleCmd = new SimpleCmd();
//		simpleCmd.setCmd(0x21);
//		hex = simpleCmd.toHex();
//		log.info("获取血氧测量模式开关状态 hex:" + hex);
//		success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
//				HW805BandCmd.SIMPLE_WRITE_CHARACTERISTIC_UUID, hex, true);
//		assertTrue(success);
//		Thread.sleep(10000);
//
//		// 获取血氧测量数据
//		simpleCmd = new SimpleCmd();
//		simpleCmd.setCmd(0x22);
//		hex = simpleCmd.toHex();
//		log.info("获取血氧测量数据 hex:" + hex);
//		success = hw805Handler.writeHex(gatewayMac, hw805Mac, HW805BandCmd.MAIN_SERVICE_UUID,
//				HW805BandCmd.SIMPLE_WRITE_CHARACTERISTIC_UUID, hex, true);
//		assertTrue(success);
//		Thread.sleep(5000);

	}

	@Test
	public void testHW805Data() throws Exception {

		int seq = 1;
		// TODO set utc
		AppLayerData appLayerData = new AppLayerData();
		appLayerData.setCmd(0x01);
		appLayerData.setSeq(seq++);
		appLayerData.setVersion(1);
		List<AppLayerKeyValueData> payload = new ArrayList<HW805BandCmd.AppLayerData.AppLayerKeyValueData>();
		AppLayerKeyValueData keyValueData = new AppLayerKeyValueData();
		keyValueData.setKey(0x08);
		keyValueData.setKeyValue(ByteUtil.intToBytes((int) (System.currentTimeMillis() / 1000)));
		keyValueData.setKeyLength(4);
		keyValueData.setAckType(AckType.CONFIRM_ACK);
		payload.add(keyValueData);
		appLayerData.setPayload(payload);
		List<TransportLayerData> transportLayerDataList = appLayerData.toTransportLayerData();
		for (TransportLayerData transportLayerData : transportLayerDataList) {
			String hex = transportLayerData.toHex();
			log.info("write data:" + hex);
		}
		// 拉取数据
		appLayerData = new AppLayerData();
		appLayerData.setCmd(0x04);
		appLayerData.setSeq(seq++);
		appLayerData.setVersion(1);
		payload = new ArrayList<HW805BandCmd.AppLayerData.AppLayerKeyValueData>();
		keyValueData = new AppLayerKeyValueData();
		keyValueData.setKey(0x00);
		keyValueData.setAckType(AckType.DATA_ACK);
		payload.add(keyValueData);
		appLayerData.setPayload(payload);
		transportLayerDataList = appLayerData.toTransportLayerData();
		for (TransportLayerData transportLayerData : transportLayerDataList) {
			String hex = transportLayerData.toHex();
			log.info("write data:" + hex);
		}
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
//			log.info(msg);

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
//				log.info("received mqtt msg:" + msg + ",解析后的数据：" + JsonUtils.toJson(bleRecord));

				break;
			}
			case "data.notification": {
				log.info(msg);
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
					String characteristic = notificationState.getCharacteristic();
					if (StringUtils.equals(notificationState.getDataType(), "notification")) {
						try {
							// mioPOD PUSH或响应的数据
//							if (handle == MioPODCmd.PUSH_NOTIFY_HANDLE || handle == MioPODCmd.GET_NOTIFY_HANDLE) {
//								miopodHandler.handleMioPodPushOrGetNotifyData(gatewayMac, mac, value);
//							} else if (handle == MioPODCmd.POST_NOTIFY_HANDLE) {
//								miopodHandler.handleMioPodPostNotifyData(gatewayMac, mac, value);
//							}
							if (StringUtils.equalsIgnoreCase(characteristic,
									HW805BandCmd.MAIN_NOTIFY_CHARACTERISTIC_UUID)
									|| StringUtils.equalsIgnoreCase(characteristic,
											HW805BandCmd.MAIN_NOTIFY_CHARACTERISTIC_UUID_SHORT)) {
								// 主协议
								hw805Handler.handleBlob(gatewayMac, mac, value);
							} else if (StringUtils.equalsIgnoreCase(characteristic,
									HW805BandCmd.SIMPLE_NOTIFY_CHARACTERISTIC_UUID)
									|| StringUtils.equalsIgnoreCase(characteristic,
											HW805BandCmd.SIMPLE_NOTIFY_CHARACTERISTIC_UUID_SHORT)) {
								// 简单协议
								hw805Handler.handleSimpleCmd(gatewayMac, mac, value);
							} else if (StringUtils.equalsIgnoreCase(characteristic,
									HW805BandCmd.HEART_RATE_NOTIFY_CHARACTERISTIC_UUID)
									|| StringUtils.equalsIgnoreCase(characteristic,
											HW805BandCmd.HEART_RATE_NOTIFY_CHARACTERISTIC_UUID_SHORT)) {
								// 实时心率数据
								hw805Handler.handleRealtimeHeartRate(gatewayMac, mac, value);
							}
						} catch (Exception e) {
							log.warn(JsonUtils.toJson(e));
						}
					}
				}
				break;
			}
			case "data.connection_state": {
				log.info(msg);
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
				log.info(msg);
				// API响应 TODO
				ApiReplyData apiReplyData = (ApiReplyData) gatewayMqttMessage.getData();
				if (apiReplyData != null && apiReplyData.getBody() != null) {
					ApiReplyBody apiReplyBody = apiReplyData.getBody();
					if (StringUtils.equals(apiReplyBody.getService(), CommonUUID.BATTERY_LEVEL_SERVICE_UUID)
							&& StringUtils.equals(apiReplyBody.getCharacteristic(),
									CommonUUID.BATTERY_LEVEL_CHARACTERISTIC_UUID)) {
						String batteryLevelHex = apiReplyBody.getValue();
						if (!StringUtils.isEmpty(batteryLevelHex)) {
							Integer batteryLevel = null;
							try {
								batteryLevel = Integer.parseInt(batteryLevelHex, 16);
							} catch (Exception e) {
								log.warn(e.getMessage());
							}
							log.info("电量：{}", batteryLevel);
						}
					}
				}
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
