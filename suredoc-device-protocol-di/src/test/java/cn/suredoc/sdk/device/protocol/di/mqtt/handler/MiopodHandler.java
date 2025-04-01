package cn.suredoc.sdk.device.protocol.di.mqtt.handler;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.net.ssl.SSLSocketFactory;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.common.MqttMessage;

import com.alibaba.fastjson.JSONObject;

import cn.hutool.core.util.HexUtil;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.base.utils.UUIDUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.RequestOrAckData;
import cn.suredoc.sdk.device.protocol.di.event.MioPODMessageEvent;
import cn.suredoc.sdk.device.protocol.di.event.MioPODRequestOrAckEvent;
import cn.suredoc.sdk.device.protocol.di.model.mqtt.GatewayMqttMessage;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttClientConfig;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttClientFactory;
import cn.suredoc.sdk.device.protocol.di.mqtt.MqttUtils;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.DayStatistic;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.DeviceInfo;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RHRRecord;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RHRResult;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RealTimeData;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RecordInfo;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RestingData;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.SlaverRsp;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.SynRecordProgress;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.TrainingLoad;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.WorkoutStatistic;
import lombok.extern.slf4j.Slf4j;

/**
 * 心率带数据处理
 */
@Slf4j
public class MiopodHandler extends BaseMqttTest {
	// blob数据块缓存 TODO use cache db
	private static final Map<String, List<BlobData>> blobMap = Collections.synchronizedMap(new LinkedHashMap<>());
	private MqttAsyncClient client;

	public MiopodHandler() {
		try {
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
			client = mqttClientFactory.newClient(clientConfig);
		} catch (Exception e) {
			log.warn(e.getMessage());
		}
	}

	/**
	 * 查询缓存的blob数据块
	 * 
	 * @param mac
	 * @param sid
	 * @return
	 */
	private List<BlobData> getCachedBlobList(String mac, int sid) {
		return blobMap.get(mac + ":" + sid);
	}

	/**
	 * 清除blob缓存
	 * 
	 * @param mac
	 * @param sid
	 */
	private void clearCachedBlobList(String mac, int sid) {
		blobMap.remove(mac + ":" + sid);
	}

	/**
	 * 缓存blob数据块
	 * 
	 * @param mac
	 * @param sid
	 * @param blobData
	 */
	private void addBlob(String mac, int sid, BlobData blobData) {
		List<BlobData> list = null;
		if (blobData.isFirst()) {
			list = new ArrayList<>();
		} else {
			list = getCachedBlobList(mac, sid);
			if (CollectionUtils.isEmpty(list)) {
				// 丢包，异常终止
				return;
			}
		}
		list.add(blobData);
		blobMap.put(mac + ":" + sid, list);
	}

	/**
	 * 处理未传输完成的blob数据块
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        MIOPOD MAC
	 * @param blobData   数据块
	 */
	private void handleUnFinishBlob(String gatewayMac, String mac, BlobData blobData) {
		// 分段数据，第一包
		if (blobData.isFirst()) {
			addBlob(mac, blobData.getSid(), blobData);
			return;
		}
		// 分段数据，第N包（不含第一包和结尾的最后一包）
		List<BlobData> list = getCachedBlobList(mac, blobData.getSid());
		if (CollectionUtils.isEmpty(list)) {
			// 异常终止
			return;
		}
		BlobData firstBlobData = list.get(0);
		// 未收到第一条数据
		if (firstBlobData.getOid() == 0) {
			// 异常终止
			return;
		}
		BlobData latest = list.get(list.size() - 1);
		if (blobData.getSeq() == latest.getSeq() + 1) {
			addBlob(mac, blobData.getSid(), blobData);
			// 每接收5条反馈一次
			if (blobData.getSeq() % 5 == 0) {
				success(firstBlobData.getOid(), blobData.getSid(), blobData.getSeq(), gatewayMac, mac);
			}
		} else if (blobData.getSeq() > latest.getSeq() + 1) {
			// 丢包，异常终止
			error(firstBlobData.getOid(), blobData.getSid(), gatewayMac, mac);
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
		BlobData blobData = BlobData.parseFromHex(value);
		if (blobData == null) {
			return;
		}
		log.info(JsonUtils.toJson(blobData));
		if (!blobData.isFinish()) {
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
	 * 处理传输完成的blob数据块
	 * 
	 * @param gateway   基站MAC
	 * @param miopodMac MIOPOD MAC
	 * @param blobData  数据块
	 */
	private void handleFinishBlob(String gateway, String miopodMac, BlobData blobData) {
		// 数据块传输完成
		byte[] bytes = null;
		int oid = 0;
		int sid = blobData.getSid();
		int seq = blobData.getSeq();
		// 数据未分段
		if (blobData.isFirst()) {
			bytes = blobData.getBlob();
			oid = blobData.getOid();
		} else {
			// 缓存的数据块
			List<BlobData> list = getCachedBlobList(miopodMac, blobData.getSid());
			// 未收到前面的包
			if (CollectionUtils.isEmpty(list)) {
				// 异常终止
				log.warn("未收到前面的包");
				return;
			}
			BlobData firstBlobData = list.get(0);
			// 未收到第一包
			if (firstBlobData.getOid() == 0) {
				// 异常终止
				log.warn("未收到第一包");
				return;
			}
			oid = firstBlobData.getOid();
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			try {
				for (BlobData cachedBlobData : list) {
					bos.write(cachedBlobData.getBlob());
				}
				if (blobData.getBlob() != null) {
					bos.write(blobData.getBlob());// 最后一笔
				}
				bos.flush();
				// 接收数据块完成，清理缓存
				clearCachedBlobList(miopodMac, blobData.getSid());
				bytes = bos.toByteArray();
			} catch (Exception e) {
				log.warn(e.getMessage());
			} finally {
				IOUtils.closeQuietly(bos);
			}
		}

		String hex = HexUtils.toHex(bytes);
		log.debug("hex:" + hex);
		byte[] blogBytes = null;
		try {
			blogBytes = Arrays.copyOf(bytes, bytes.length - 2);
			// validate crc16
			byte[] crc16Arr = Arrays.copyOfRange(bytes, bytes.length - 2, bytes.length);
			// 小端，倒序
			ArrayUtils.reverse(crc16Arr);
			long crc16InData = HexUtil.hexToLong(HexUtil.encodeHexStr(crc16Arr));
			long crc16 = MioPODCmd.crc16(blogBytes);
			if (crc16 != crc16InData) {
				log.warn("invalid crc16 in data:" + crc16InData + ",crc16:" + crc16);
				error(oid, blobData.getSid(), gateway, miopodMac);
				return;
			}
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
		// miopod mac
		String mac = miopodMac.replaceAll(":", "");
		// 上传数据的基站MAC地址
		String gatewayMac = gateway.replaceAll(":", "");
		MioPODMessageEvent miopodMessage = new MioPODMessageEvent();
		miopodMessage.setGatewayMac(gatewayMac);
		miopodMessage.setMac(mac);
		miopodMessage.setTime(System.currentTimeMillis());
		miopodMessage.setMiopodCmd(oid);
		miopodMessage.setData(blogBytes);
		// 给MIOPOD的响应数据
		String response = null;
		try {
			switch (oid) {
			case MioPODCmd.PAIR_CMD: {
				// 配对或验证
				SlaverRsp record = MioPODPB.SlaverRsp.parseFrom(blogBytes);
				log.info("随机数：" + record.getRandS());
				log.info("验证状态：" + record.getStatus());
				break;
			}
			case MioPODCmd.REAL_TIME_DATA_CMD: {
				// 实时心率
				RealTimeData record = MioPODPB.RealTimeData.parseFrom(blogBytes);
				// 是否处于充电状态
				boolean charging = (MioPODPB.StatusBitsMask.STATUS_BITS_MASK_CHARGING_VALUE
						& record.getSystemStatusBits()) == MioPODPB.StatusBitsMask.STATUS_BITS_MASK_CHARGING_VALUE;
				// 是否处于暂停状态
				boolean paused = (MioPODPB.StatusBitsMask.STATUS_BITS_MASK_PAUSED_VALUE
						& record.getSystemStatusBits()) == MioPODPB.StatusBitsMask.STATUS_BITS_MASK_PAUSED_VALUE;
				// 是否处于运动中
				boolean workout = (MioPODPB.StatusBitsMask.STATUS_BITS_MASK_WROKOUT_VALUE
						& record.getSystemStatusBits()) == MioPODPB.StatusBitsMask.STATUS_BITS_MASK_WROKOUT_VALUE;
				log.info("实时心率：" + record.getHeartRate() + "，状态" + record.getSystemStatusBits() + "，是否充电中：" + charging
						+ "，是否暂停中：" + paused + "，是否运动中：" + workout + ",电量：" + record.getBatteryPercent() + ",当天总步数："
						+ record.getTotalSteps() + ",当天总卡路里：" + record.getTotalCalorie() + ",当前步频："
						+ record.getRunCadence() + ",当前workout时长：" + record.getWorkoutTime() + ",有效workout时长："
						+ record.getValidWorkoutTime() + ",当前workout卡路里：" + record.getWorkoutCalorie());
				break;
			}
			case MioPODCmd.RESTING_DATA_CMD: {
				// 静息心率实时数据
				RestingData record = MioPODPB.RestingData.parseFrom(blogBytes);
				log.info("静息心率实时数据：" + record.getRestingHr());
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.RHR_RECORD_CMD: {
				// 静息心率记录
				RHRRecord record = MioPODPB.RHRRecord.parseFrom(blogBytes);
				List<RHRResult> resultList = record.getResultList();
				for (RHRResult rhrResult : resultList) {
					log.info("静息心率记录：" + "索引：" + rhrResult.getIndex());
					log.info("静息心率：" + rhrResult.getRestingHr());
				}
				// 反馈
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.DAY_STATISTIC_CMD: {
				// 每天运动数据统计
				DayStatistic record = MioPODPB.DayStatistic.parseFrom(blogBytes);
				log.info("每天运动数据统计：时间戳" + record.getTimeUtc() + "," + formatUtc(record.getTimeUtc()));
				log.info("总步数：" + record.getTotalSteps());
				log.info("总卡路里：" + record.getTotalCalorie());
				TrainingLoad trainingLoad = record.getTrainingLoad();
				if (trainingLoad != null) {
					log.info("训练负荷：wtlSum:" + trainingLoad.getWtlSum());
					log.info("WtlSumOptimalMin:" + trainingLoad.getWtlSumOptimalMin());
					log.info("WtlSumOptimalMax:" + trainingLoad.getWtlSumOptimalMax());
					log.info("WtlSumOverreaching:" + trainingLoad.getWtlSumOverreaching());
				}
				// 反馈
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.WORKOUT_STATISTIC_CMD: {
				// 单次运动数据统计
				WorkoutStatistic record = MioPODPB.WorkoutStatistic.parseFrom(blogBytes);
				log.info("单次运动数据统计：" + "索引：" + record.getIndex() + ",开始时间：" + record.getBeginTimeUtc() + ","
						+ formatUtc(record.getBeginTimeUtc()) + ",结束时间：" + record.getEndTimeUtc() + ","
						+ formatUtc(record.getEndTimeUtc()) + ",总步数：" + record.getTotalSteps() + ",总卡路里："
						+ record.getTotalCalorie() + ",平均心率：" + record.getAverageHr() + ",最大心率：" + record.getMaxHr()
						+ ",训练恢复时间：" + record.getRecoveryTime());
				// 反馈
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.RECORD_INFO_CMD: {
				// 运动记录
				RecordInfo record = MioPODPB.RecordInfo.parseFrom(blogBytes);
				log.info("运动记录：" + "索引：" + record.getIndex());
				log.info("时间戳：" + record.getTimeUtc() + "," + formatUtc(record.getTimeUtc()));
				log.info("时间步长：" + record.getTimeStep());
				log.info("数据条数：" + record.getItems());
				byte[] hrarray = record.getHeartRate().toByteArray();
				List<Integer> hrList = new ArrayList<>();
				for (byte hr : hrarray) {
					hrList.add(Byte.toUnsignedInt(hr));
				}
				log.info("心率值：" + JsonUtils.toJson(hrList));
				// 反馈
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.SYN_RECORD_PROGRESS_CMD: {
				// 同步记录进度指示
				SynRecordProgress record = MioPODPB.SynRecordProgress.parseFrom(blogBytes);
				log.debug("同步记录进度:" + record.getProgress());
				// 反馈
				response = successResponse(oid, sid, seq);
				break;
			}
			case MioPODCmd.DEVICE_INFO_CMD: {
				DeviceInfo record = MioPODPB.DeviceInfo.parseFrom(blogBytes);
				log.info("设备信息：" + "硬件版本：" + record.getHardwareVersion());
				log.info("固件版本：" + record.getSoftwareVersion());
				log.info("SN：" + record.getSerialNumber());
				log.info("OTA升级方式：" + record.getOtaType());
				break;
			}
			}

		} catch (Exception e) {
			log.warn(e.getMessage());
			miopodMessage.setData(null);
		}
		if (!StringUtils.isEmpty(response)) {
			publishResponse(response, gateway, miopodMac);
		}
	}

	private void publishResponse(String response, String gatewayMac, String device) {
		try {
			GatewayMqttMessage mqttMessage = new GatewayMqttMessage();
			mqttMessage.setGateway(MacUtils.convertMac(gatewayMac));
			mqttMessage.setAction("api");
			mqttMessage.setId(UUIDUtils.uuid());
			JSONObject jsonData = new JSONObject();
			jsonData.put("method", "GET");
			jsonData.put("url", "/gatt/nodes/" + MacUtils.convertMac(device) + "/services/" + MioPODCmd.SERVICE_UUID
					+ "/characteristics/" + MioPODCmd.PUSH_WRITE_UUID + "/value/" + response + "?noresponse=0");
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
	private String successResponse(int oid, int sid, int seq) {
		// 反馈
		RequestOrAckData requestBlobData = new RequestOrAckData();
		requestBlobData.setOid(oid);
		requestBlobData.setSid(sid);
		requestBlobData.setStatus(RequestOrAckData.ING_STATUS);
		requestBlobData.setSeq(seq);
		return requestBlobData.toHex();
	}

	private void success(int oid, int sid, int seq, String gatewayMac, String device) {
		// 反馈
		try {
			String response = successResponse(oid, sid, seq);
			publishResponse(response, gatewayMac, device);
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
	}

	private void error(int oid, int sid, String gatewayMac, String device) {
		// 清除缓存
		clearCachedBlobList(device, sid);
		// 反馈
		try {
			log.warn("error");
			RequestOrAckData requestBlobData = new RequestOrAckData();
			requestBlobData.setOid(oid);
			requestBlobData.setSid(sid);
			requestBlobData.setStatus(RequestOrAckData.ERROR_STATUS);
			requestBlobData.setCode(3);// 错误码
			String response = requestBlobData.toHex();
			publishResponse(response, gatewayMac, device);
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
	}

	public String formatUtc(int utc) {
		return DateFormatUtils.format(Long.valueOf(utc) * 1000, "yyyy-MM-dd HH:mm:ss");
	}

	/**
	 * 处理PUSH或GET通知的数据
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        MIOPOD MAC
	 * @param value      十六进制数据
	 */
	public void handleMioPodPushOrGetNotifyData(String gatewayMac, String mac, String value) {
		this.handleBlob(gatewayMac, mac, value);
	}

	/**
	 * 处理POST通知的数据
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        MIOPOD MAC
	 * @param value      十六进制数据
	 */
	public void handleMioPodPostNotifyData(String gatewayMac, String mac, String value) {
		// 下发的数据反馈状态
		RequestOrAckData requestBlob = RequestOrAckData.parseFromHex(value);
		if (requestBlob == null) {
			return;
		}
		log.debug(JsonUtils.toJson(requestBlob));
		MioPODRequestOrAckEvent message = new MioPODRequestOrAckEvent();
		message.setData(requestBlob);
		message.setGatewayMac(gatewayMac);
		message.setMac(mac);
		message.setTime(System.currentTimeMillis());
		this.handleMioPODRequestOrAckMessage(message);
	}

	/**
	 * 处理MIOPOD请求或响应数据
	 *
	 * @param message
	 */
	public void handleMioPODRequestOrAckMessage(MioPODRequestOrAckEvent message) {
		// TODO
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
	 * 连接mioPOD
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        miopOD MAC
	 */
	public boolean connectMioPOD(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "random");
		return connectBleDevice(gatewayMac, mac, options);
	}

}
