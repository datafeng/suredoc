package cn.suredoc.sdk.device.protocol.di.ac.handler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import com.google.protobuf.InvalidProtocolBufferException;

import cn.hutool.core.util.HexUtil;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.RequestOrAckData;
import cn.suredoc.sdk.device.protocol.di.ac.ACService;
import cn.suredoc.sdk.device.protocol.di.event.MioPODMessageEvent;
import cn.suredoc.sdk.device.protocol.di.event.MioPODRequestOrAckEvent;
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
 * 心率带手环数据处理
 * 
 * @author grit
 *
 */
@Slf4j
public class MiopodHandler extends ACService {
	// blob数据块缓存 TODO cache
	private static final Map<String, List<BlobData>> blobMap = Collections.synchronizedMap(new LinkedHashMap<>());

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
	 * @param ap       基站MAC
	 * @param device   MIOPOD MAC
	 * @param blobData 数据块
	 */
	private void handleUnFinishBlob(String ap, String device, BlobData blobData) {
		// 分段数据，第一包
		if (blobData.isFirst()) {
			addBlob(device, blobData.getSid(), blobData);
			return;
		}
		// 分段数据，第N包（不含第一包和结尾的最后一包）
		List<BlobData> list = getCachedBlobList(device, blobData.getSid());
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
			addBlob(device, blobData.getSid(), blobData);
			// 每接收5条反馈一次
			if (blobData.getSeq() % 5 == 0) {
				success(firstBlobData.getOid(), blobData.getSid(), blobData.getSeq(), ap, device);
			}
		} else if (blobData.getSeq() > latest.getSeq() + 1) {
			// 丢包，异常终止
			error(firstBlobData.getOid(), blobData.getSid(), ap, device);
			return;
		} else {
			// 设备重传已经传过的数据，跳过，等待传输未传输过的数据
			return;
		}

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
		log.info("格式1数据：" + JsonUtils.toJson(requestBlob));
		MioPODRequestOrAckEvent message = new MioPODRequestOrAckEvent();
		message.setData(requestBlob);
		message.setGatewayMac(gatewayMac);
		message.setMac(mac);
		message.setTime(System.currentTimeMillis());
		// TODO
	}

	/**
	 * 处理blob数据
	 * 
	 * @param ap
	 * @param device
	 * @param value
	 */
	public void handleBlob(String ap, String device, String value) {
		// blob
		BlobData blobData = BlobData.parseFromHex(value);
		if (blobData == null) {
			return;
		}
		log.info(JsonUtils.toJson(blobData));
		if (!blobData.isFinish()) {
			// 分段数据，第一包
			handleUnFinishBlob(ap, device, blobData);
			return;
		}
		// 处理传输完成的blob数据块
		handleFinishBlob(ap, device, blobData);
	}

	/**
	 * 处理传输完成的blob数据块
	 * 
	 * @param ap       基站MAC
	 * @param device   MIOPOD MAC
	 * @param blobData 数据块
	 */
	private void handleFinishBlob(String ap, String device, BlobData blobData) {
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
			List<BlobData> list = getCachedBlobList(device, blobData.getSid());
			// 未收到前面的包
			if (CollectionUtils.isEmpty(list)) {
				// 异常终止
				return;
			}
			BlobData firstBlobData = list.get(0);
			// 未收到第一包
			if (firstBlobData.getOid() == 0) {
				// 异常终止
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
				clearCachedBlobList(device, blobData.getSid());
				bytes = bos.toByteArray();
			} catch (IOException e) {
				log.warn(e.getMessage());
			} finally {
				IOUtils.closeQuietly(bos);
			}
		}

		String hex = HexUtils.toHex(bytes);
		log.debug("hex:" + hex);
		// miopod mac
		String mac = device.replaceAll(":", "");
		// 上传数据的基站MAC地址
		String gatewayMac = ap.replaceAll(":", "");
		// validate crc16
		byte[] blogBytes = Arrays.copyOf(bytes, bytes.length - 2);
		// validate crc16
		byte[] crc16Arr = Arrays.copyOfRange(bytes, bytes.length - 2, bytes.length);
		// 小端，倒序
		ArrayUtils.reverse(crc16Arr);
		long crc16InData = HexUtil.hexToLong(HexUtil.encodeHexStr(crc16Arr));
		long crc16 = MioPODCmd.crc16(blogBytes);
		if (crc16 != crc16InData) {
			log.warn("invalid crc16 in data:" + crc16InData + ",crc16:" + crc16);
			error(oid, blobData.getSid(), gatewayMac, mac);
			// 断开连接
			diClient.disconnectBleDevice(gatewayMac, mac);
			return;
		}

		MioPODMessageEvent miopodMessage = new MioPODMessageEvent();
		miopodMessage.setGatewayMac(gatewayMac);
		miopodMessage.setMac(mac);
		miopodMessage.setTime(System.currentTimeMillis());
		miopodMessage.setMiopodCmd(oid);
		miopodMessage.setData(bytes);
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
				// 是否处于暂停状态
				boolean paused = (MioPODPB.StatusBitsMask.STATUS_BITS_MASK_PAUSED_VALUE
						& record.getSystemStatusBits()) == MioPODPB.StatusBitsMask.STATUS_BITS_MASK_PAUSED_VALUE;
				// 是否处于运动中
				boolean workout = (MioPODPB.StatusBitsMask.STATUS_BITS_MASK_WROKOUT_VALUE
						& record.getSystemStatusBits()) == MioPODPB.StatusBitsMask.STATUS_BITS_MASK_WROKOUT_VALUE;
				log.info("实时心率：" + record.getHeartRate() + "，状态" + record.getSystemStatusBits() + "，是否暂停中：" + paused
						+ "，是否运动中：" + workout + ",电量：" + record.getBatteryPercent() + ",当天总步数：" + record.getTotalSteps()
						+ ",当天总卡路里：" + record.getTotalCalorie() + ",当前步频：" + record.getRunCadence() + ",当前workout时长："
						+ record.getWorkoutTime() + ",有效workout时长：" + record.getValidWorkoutTime() + ",当前workout卡路里："
						+ record.getWorkoutCalorie());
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

		} catch (InvalidProtocolBufferException e) {
			log.warn(JsonUtils.toJson(e));
			miopodMessage.setData(null);
		}
		if (miopodMessage.getData() != null) {
			if (!StringUtils.isEmpty(response)) {
				String responseMessage = response;
				boolean writeResponse = diClient.writeHex(ap, device, MioPODCmd.PUSH_WRITE_HANDLE, responseMessage);
				log.debug("write success response:" + responseMessage + "->" + writeResponse);
			}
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

	private void success(int oid, int sid, int seq, String ap, String device) {
		// 反馈
		try {
			String response = successResponse(oid, sid, seq);
			boolean writeResponse = diClient.writeHex(ap, device, MioPODCmd.PUSH_WRITE_HANDLE, response);
			log.debug("write success response:" + response + "->" + writeResponse);
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
	}

	private void error(int oid, int sid, String ap, String device) {
		// 清除缓存
		clearCachedBlobList(device, sid);
		// 反馈
		try {
			RequestOrAckData requestBlobData = new RequestOrAckData();
			requestBlobData.setOid(oid);
			requestBlobData.setSid(sid);
			requestBlobData.setStatus(RequestOrAckData.ERROR_STATUS);
			requestBlobData.setCode(3);// 错误码
			String response = requestBlobData.toHex();
			boolean writeResponse = diClient.writeHex(ap, device, MioPODCmd.PUSH_WRITE_HANDLE, response);
			log.debug("write error response:" + response + "->" + writeResponse);
		} catch (Exception e) {
			log.warn(e.getMessage());
			return;
		}
	}

	public String formatUtc(int utc) {
		return DateFormatUtils.format(Long.valueOf(utc) * 1000, "yyyy-MM-dd HH:mm:ss");
	}

}
