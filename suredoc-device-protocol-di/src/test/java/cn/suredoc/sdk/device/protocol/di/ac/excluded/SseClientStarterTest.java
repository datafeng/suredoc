package cn.suredoc.sdk.device.protocol.di.ac.excluded;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;

import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.media.sse.EventSource;
import org.glassfish.jersey.media.sse.InboundEvent;
import org.glassfish.jersey.media.sse.SseFeature;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSONObject;

import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import cn.suredoc.sdk.device.protocol.di.ac.handler.MioBandHandler;
import cn.suredoc.sdk.device.protocol.di.ac.handler.MiopodHandler;
import cn.suredoc.sdk.device.protocol.di.ac.handler.RopeHandler;
import cn.suredoc.sdk.device.protocol.di.client.DIClient.DIClientType;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent;
import cn.suredoc.sdk.device.protocol.di.event.DeviceConnectionStateEvent.ConnectionState;
import cn.suredoc.sdk.device.protocol.di.event.GatewayStateEvent;
import cn.suredoc.sdk.device.protocol.di.event.GatewayStateEvent.GatewaySource;
import cn.suredoc.sdk.device.protocol.di.event.GatewayStateEvent.State;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SseClientStarterTest extends BaseDIClientTest {

	private EventSource eventSource;
	private EventSource connectionStatusEventSource;
	// sse client最后活跃时间戳
	private long lastAliveTimestamp = System.currentTimeMillis();
	private Client sseClient = ClientBuilder.newBuilder().register(SseFeature.class)
			.connectTimeout(30, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build();

	private MioBandHandler mioBandHandler = new MioBandHandler();
	private MiopodHandler miopodHandler = new MiopodHandler();
	private RopeHandler ropeHandler = new RopeHandler();

	/**
	 * <b>启动SSE客户端</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code>
	 */
	@Test
	public void testStartSseClient() {
		if (diClient == null) {
			return;
		}
		// 启动SSE客户端
		startSseClient();
		// 检查SSE客户端存活
		checkSseClient();
		while (true) {
		}
	}

	/**
	 * 启动SSE客户端
	 */
	private void startSseClient() {
		if (eventSource != null) {
			try {
				eventSource.close();
			} catch (Exception e) {
				log.error(e.getMessage());
			}
		}
		if (connectionStatusEventSource != null) {
			try {
				connectionStatusEventSource.close();
			} catch (Exception e) {
				log.error(e.getMessage());
			}
		}
		log.info("start sse client.");
		eventSource = new EventSource(sseClient.target(diClient.getNotifyUrl())) {
			@Override
			public void onEvent(InboundEvent inboundEvent) {
				onInboundEvent(inboundEvent);
			}
		};
		// 本地网关单独订阅设备连接事件
		if (diClient.getType() == DIClientType.LOCAL) {
			connectionStatusEventSource = new EventSource(sseClient.target(diClient.getConnectionStatusNotifyUrl())) {
				@Override
				public void onEvent(InboundEvent inboundEvent) {
					onLocalGatewayConnectionStatusEvent(inboundEvent);
				}
			};
		}

	}

	/**
	 * 超过60秒没有事件时，重启sse client
	 */
	private void checkSseClient() {
		Executors.newScheduledThreadPool(1).scheduleAtFixedRate(() -> {
			// 超过60秒没有事件时，重启sse client
			if (System.currentTimeMillis() - lastAliveTimestamp > 60000) {
				startSseClient();
			}
		}, 30000, 30000, TimeUnit.MILLISECONDS);
	}

	/**
	 * 处理消息事件
	 * 
	 * @param inboundEvent
	 */
	private void onInboundEvent(InboundEvent inboundEvent) {
		lastAliveTimestamp = System.currentTimeMillis();
		String data = inboundEvent.readData(String.class);
		if (StringUtils.isEmpty(data)) {
			log.debug("没有新的数据");
			return;
		}
		log.info(data);
		JSONObject jsonObject = JSONObject.parseObject(data);
		// 数据类型
		String dataType = jsonObject.getString("dataType");
		if (StringUtils.isEmpty(dataType)) {
			return;
		}
		switch (dataType) {
		case "ap_state": {
			// 基站状态变更
			// {"ap":"CC:1B:E0:E3:10:60","dataType":"ap_state","status":"online","online_time":1694424246371,"model":"M1000","ip":"218.204.253.62","mac":"CC:1B:E0:E3:10:60","version":"2.2.0.2301061136","uptime":0,"first":"
			// ","localip":"10.227.203.173"}
			// {"dataType":"ap_state","ap":"CC:1B:E0:E3:10:60","mac":"CC:1B:E0:E3:10:60","status":"offline","offline_time":1694424242427}
			// 基站MAC地址
			String ap = jsonObject.getString("ap");
			// 基站MAC地址
			String gatewayMac = ap.replaceAll(":", "");
			// 基站状态
			String status = jsonObject.getString("status");
			// 基站型号
			String model = jsonObject.getString("model");
			GatewayStateEvent stateEvent = new GatewayStateEvent();
			stateEvent.setSource(GatewaySource.AC);
			stateEvent.setGatewayMac(gatewayMac);
			stateEvent.setModel(model);
			stateEvent.setTimestamp(System.currentTimeMillis());
			stateEvent.setState("online".equalsIgnoreCase(status) ? State.ONLINE : State.OFFLINE);
			// TODO
			break;
		}
		case "connection_state": {
			// 基站MAC地址
			String ap = jsonObject.getString("ap");
			String device = jsonObject.getString("handle");
			// 上传数据的基站MAC地址
			String gatewayMac = ap.replaceAll(":", "");
			// MIOPOD等蓝牙设备 MAC地址
			String mac = device.replaceAll(":", "");
			// 连接状态变更
			String connectionState = jsonObject.getString("connectionState");
			log.info("gateway mac:" + gatewayMac + ",mac:" + mac + " " + connectionState);

			DeviceConnectionStateEvent connectionStateData = new DeviceConnectionStateEvent();
			connectionStateData.setGatewayMac(gatewayMac);
			connectionStateData.setMac(mac);
			connectionStateData.setState(
					"connected".equals(connectionState) ? ConnectionState.CONNECTED : ConnectionState.DISCONNECTED);
			connectionStateData.setTimestamp(System.currentTimeMillis());
			// TODO
			break;
		}
		case "notification": {
			// 基站MAC地址（仅AC管理数据通知有基站MAC，本地网关情况没有此参数，需自行保存网关地址）
			String ap = jsonObject.getString("ap");
			// 上传数据的基站MAC地址
			String gatewayMac = ap == null ? super.gatewayMac : ap.replaceAll(":", "");
			// 蓝牙终端MAC地址（AC管理）
			String device = jsonObject.getString("device");
			// 蓝牙终端MAC地址（本地网关）
			String id = jsonObject.getString("id");
			// MIOPOD等蓝牙设备 MAC地址
			String mac = device == null ? id.replaceAll(":", "") : device.replaceAll(":", "");
			// 数据
			String value = jsonObject.getString("value");
			if (StringUtils.isEmpty(value)) {
				return;
			}
			int handle = jsonObject.getIntValue("handle");
			// mioPOD PUSH或响应的数据
			if (handle == MioPODCmd.PUSH_NOTIFY_HANDLE || handle == MioPODCmd.GET_NOTIFY_HANDLE) {
				// TODO 仅处理测试设备
				if (StringUtils.equals(mac, miopodMac)) {
					miopodHandler.handleMioPodPushOrGetNotifyData(gatewayMac, mac, value);
				}
			} else if (handle == MioPODCmd.POST_NOTIFY_HANDLE) {
				// TODO 仅处理测试设备
				if (StringUtils.equals(mac, miopodMac)) {
					// 下发的数据反馈状态
					miopodHandler.handleMioPodPostNotifyData(gatewayMac, mac, value);
				}
				return;
			} else if (handle == MioBandCmd.NOTIFY_HANDLE) {
				// TODO 仅处理测试设备
				if (StringUtils.equals(mac, miobandMac)) {
					// Mio手环数据通知
					mioBandHandler.handleMioBandNotifyData(gatewayMac, mac, value);
				}
			}
			break;
		}
		case "indication": {
			// 基站MAC地址
			String ap = jsonObject.getString("ap");
			String device = jsonObject.getString("device");
			// 上传数据的基站MAC地址
			String gatewayMac = ap.replaceAll(":", "");
			// MIOPOD等蓝牙设备 MAC地址
			String mac = device.replaceAll(":", "");
			// 数据
			String value = jsonObject.getString("value");
			if (StringUtils.isEmpty(value)) {
				return;
			}
			int handle = jsonObject.getIntValue("handle");
			if (RopeCmd.INDICATION_HANDLE_LIST.contains(handle)) {
				// TODO 仅处理测试设备
				if (StringUtils.equals(mac, ropeMac)) {
					// 跳绳数据通知
					try {
						ropeHandler.handleRopeNotifyData(gatewayMac, mac, value);
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
			}
			break;
		}
		case "error": {
			// 异常
			// {"dataType":"error","ap":"CC:1B:E0:E1:5E:3C","code":500,"data":"router is
			// offline","info":{"id":"aa9920c0-5072-11ee-b7c5-0b2ddb46050d","key":"notify
			// CC:1B:E0:E1:5E:3C","ap":"CC:1B:E0:E1:5E:3C","method":"GET","path":"/gatt/nodes","query":{"event":1},"type":"notify","state":1}}
//			log.warn(data);
			break;
		}
		default:
			return;
		}
	}

	/**
	 * 处理本地网关连接事件
	 * 
	 * @param inboundEvent
	 */
	private void onLocalGatewayConnectionStatusEvent(InboundEvent inboundEvent) {
		lastAliveTimestamp = System.currentTimeMillis();
		String data = inboundEvent.readData(String.class);
		if (StringUtils.isEmpty(data)) {
			log.debug("没有新的数据");
			return;
		}
		log.info(data);
		JSONObject jsonObject = JSONObject.parseObject(data);
		// 基站MAC地址
		String device = jsonObject.getString("handle");
		// 上传数据的基站MAC地址
		String gatewayMac = super.gatewayMac;
		// MIOPOD等蓝牙设备 MAC地址
		String mac = device.replaceAll(":", "");
		// 连接状态变更
		String connectionState = jsonObject.getString("connectionState");
		log.info("gateway mac:" + gatewayMac + ",mac:" + mac + " " + connectionState);

		DeviceConnectionStateEvent connectionStateData = new DeviceConnectionStateEvent();
		connectionStateData.setGatewayMac(gatewayMac);
		connectionStateData.setMac(mac);
		connectionStateData.setState(
				"connected".equals(connectionState) ? ConnectionState.CONNECTED : ConnectionState.DISCONNECTED);
		connectionStateData.setTimestamp(System.currentTimeMillis());
		// TODO
	}
}
