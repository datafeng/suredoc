package cn.suredoc.sdk.device.protocol.di.mqtt.handler;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.eclipse.paho.mqttv5.common.MqttMessage;

import com.alibaba.fastjson.JSONObject;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.base.utils.UUIDUtils;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData.AckType;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.RealTimeHeartRate;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.SimpleCmd;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.TransportLayerData.TransportLayerIdentifierData;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.GatewayMqttMessage;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * HW805数据处理
 */
@Slf4j
public class HW805Handler extends BaseMqttTest {
	// blob数据块缓存 TODO use cache db
	private static final Map<String, List<TransportLayerData>> blobMap = Collections
			.synchronizedMap(new LinkedHashMap<>());

	public HW805Handler() {
		super.startMqtt(null);
	}

	/**
	 * 查询缓存的blob数据块
	 * 
	 * @param mac
	 * @return
	 */
	private List<TransportLayerData> getCachedBlobList(String mac) {
		return blobMap.get(mac);
	}

	/**
	 * 清除blob缓存
	 * 
	 * @param mac
	 */
	private void clearCachedBlobList(String mac) {
		blobMap.remove(mac);
	}

	/**
	 * 缓存blob数据块
	 * 
	 * @param mac
	 * @param blobData
	 */
	private void addBlob(String mac, TransportLayerData blobData) {
		List<TransportLayerData> list = null;
		if (blobData.getIdentifierData().getSeq() == 0) {
			list = new ArrayList<>();
		} else {
			list = getCachedBlobList(mac);
			if (CollectionUtils.isEmpty(list)) {
				// 丢包，异常终止
				return;
			}
		}
		list.add(blobData);
		blobMap.put(mac, list);
	}

	/**
	 * 处理未传输完成的blob数据块
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        MIOPOD MAC
	 * @param blobData   数据块
	 */
	private void handleUnFinishBlob(String gatewayMac, String mac, TransportLayerData blobData) {
		// 分段数据，第一包
		if (blobData.getIdentifierData().getSeq() == 0) {
			addBlob(mac, blobData);
			return;
		}
		// 分段数据，第N包（不含第一包和结尾的最后一包）
		List<TransportLayerData> list = getCachedBlobList(mac);
		if (CollectionUtils.isEmpty(list)) {
			// 异常终止
			return;
		}
		TransportLayerData latest = list.get(list.size() - 1);
		if (blobData.getIdentifierData().getSeq() == latest.getIdentifierData().getSeq() + 1) {
			addBlob(mac, blobData);
		} else if (blobData.getIdentifierData().getSeq() > latest.getIdentifierData().getSeq() + 1) {
			// 丢包，异常终止
			return;
		} else {
			// 设备重传已经传过的数据，跳过，等待传输未传输过的数据
			return;
		}

	}

	/**
	 * 处理blob数据
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param value
	 */
	public void handleBlob(String gatewayMac, String mac, String value) {
		// blob
		TransportLayerData blobData = TransportLayerData.parseFromHex(value);
		if (blobData == null) {
			return;
		}
		log.info("传输层HEX：" + value);
		log.info("传输层解析：" + JsonUtils.toJson(blobData));
		if (!blobData.getIdentifierData().isFinish() && !blobData.getIdentifierData().isSingle()) {
			// 分段数据，第一包
			handleUnFinishBlob(gatewayMac, mac, blobData);
			return;
		}
		// 处理传输完成的blob数据块
		try {
			handleFinishBlob(gatewayMac, mac, blobData);
		} catch (Exception e) {
			log.warn(e.getMessage());
		}
	}

	/**
	 * 处理简单协议数据
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param value
	 */
	public void handleSimpleCmd(String gatewayMac, String mac, String value) {
		log.info("简单协议HEX：" + value);
		SimpleCmd simpleCmd = SimpleCmd.parseFromHex(value);
		if (simpleCmd == null) {
			return;
		}
		log.info("简单协议解析：" + JsonUtils.toJson(simpleCmd));
	}

	/**
	 * 处理实时心率数据
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param value
	 */
	public void handleRealtimeHeartRate(String gatewayMac, String mac, String value) {
		log.info("实时心率数据HEX：" + value);
		RealTimeHeartRate heartRate = RealTimeHeartRate.parseFromHex(value);
		if (heartRate == null) {
			return;
		}
		log.info("实时心率数据解析：" + JsonUtils.toJson(heartRate));
	}

	/**
	 * 处理传输完成的blob数据块
	 * 
	 * @param gateway   基站MAC
	 * @param miopodMac MIOPOD MAC
	 * @param blobData  数据块
	 */
	private void handleFinishBlob(String gateway, String miopodMac, TransportLayerData blobData) {
		// 数据块传输完成
		byte[] bytes = null;
		int seq = blobData.getIdentifierData().getSeq();
		// 数据未分段
		if (seq == 0) {
			bytes = blobData.getPayload();
		} else {
			// 缓存的数据块
			List<TransportLayerData> list = getCachedBlobList(miopodMac);
			// 未收到前面的包
			if (CollectionUtils.isEmpty(list)) {
				// 异常终止
				log.warn("未收到前面的包");
				return;
			}
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			try {
				int lastSeq = 0;
				for (TransportLayerData cachedBlobData : list) {
					if (cachedBlobData.getIdentifierData().getSeq() > 0
							&& (cachedBlobData.getIdentifierData().getSeq() - 1) != lastSeq) {
						log.warn("丢包");
						return;
					}
					lastSeq = cachedBlobData.getIdentifierData().getSeq();
					if (cachedBlobData.getPayload() != null) {
						bos.write(cachedBlobData.getPayload());
					}
				}
				if (blobData.getIdentifierData().getSeq() > 0
						&& (blobData.getIdentifierData().getSeq() - 1) != lastSeq) {
					log.warn("丢包");
					return;
				}
				if (blobData.getPayload() != null) {
					bos.write(blobData.getPayload());// 最后一笔
				}
				bos.flush();
				// 接收数据块完成，清理缓存
				clearCachedBlobList(miopodMac);
				bytes = bos.toByteArray();
			} catch (Exception e) {
				log.warn(e.getMessage());
			} finally {
				IOUtils.closeQuietly(bos);
			}
		}

		String hex = HexUtils.toHex(bytes);
		log.debug("应用层hex:" + hex);
		AppLayerData tld = AppLayerData.parseFromHex(hex);
		log.info("应用层解析：" + JsonUtils.toJson(tld));
		// hw805 mac
		String mac = miopodMac.replaceAll(":", "");
		// 上传数据的基站MAC地址
		String gatewayMac = gateway.replaceAll(":", "");
		if (tld.getPayload() != null && tld.getPayload().get(0).getAckType() == AckType.NO_ACK) {
			return;
		}
		success(tld.getSeq(), gatewayMac, mac);
	}

	private void publishResponse(String response, String gatewayMac, String device) {
		try {
			GatewayMqttMessage mqttMessage = new GatewayMqttMessage();
			mqttMessage.setGateway(MacUtils.convertMac(gatewayMac));
			mqttMessage.setAction("api");
			mqttMessage.setId(UUIDUtils.uuid());
			JSONObject jsonData = new JSONObject();
			jsonData.put("method", "GET");
			jsonData.put("url",
					"/gatt/nodes/" + MacUtils.convertMac(device) + "/services/" + HW805BandCmd.MAIN_SERVICE_UUID
							+ "/characteristics/" + HW805BandCmd.MAIN_WRITE_CHARACTERISTIC_UUID + "/value/" + response
							+ "?noresponse=0");
			mqttMessage.setData(jsonData);
			mqttMessage.setTimestamp(System.currentTimeMillis());
			client.publish("down/" + MacUtils.convertMac(gatewayMac) + "/api",
					new MqttMessage(JsonUtils.toJson(mqttMessage).getBytes("UTF-8")));
		} catch (Exception e) {
			log.warn(e.getMessage());
		}
	}

	/**
	 * 成功接收的反馈
	 * 
	 * @param oid
	 * @param sid
	 * @param seq
	 * @return
	 */
	private String successResponse(int seq) {

		TransportLayerData td = new TransportLayerData();
		td.setHeader(0xff);

		TransportLayerIdentifierData id = new TransportLayerIdentifierData();
		id.setHasAck(true);
		id.setSingle(true);
//		id.setFinish(true);
		td.setIdentifierData(id);
		ByteBuf buf = ByteBufUtils.getDefaultByteBuf();
		ByteBufUtil.writeShortBE(buf, seq);
		td.setPayload(ByteBufUtil.getBytes(buf));
		ByteBufUtils.release(buf);
		return td.toHex();
	}

	private void success(int seq, String gatewayMac, String device) {
		// 反馈
		try {
			String response = successResponse(seq);
			log.info("响应数据：" + response);
			publishResponse(response, gatewayMac, device);
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
	}

}
