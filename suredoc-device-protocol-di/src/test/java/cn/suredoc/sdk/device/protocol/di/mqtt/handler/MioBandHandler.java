package cn.suredoc.sdk.device.protocol.di.mqtt.handler;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONValidator;
import com.alibaba.fastjson.JSONValidator.Type;
import com.google.protobuf.InvalidProtocolBufferException;

import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.CmdData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.FileChunkData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.FileHeader;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.FileType;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.LinkLayerData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.di.model.FileSendTask;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ActiveDataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindConfirm_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindInfo_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindReqAck_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ConnectNegotiationParm_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.DayActiveData_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ErrorCode_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.EventDisc_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileChunkSendRequest;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendCancel_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendComplete_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendRequest_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.GetFileListRsp_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.History7DayData_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.HrDataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.PressureStatusReport_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.SleepReport_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.Spo2DataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.SportDescription_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.Time_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.TodayActiveTotalGet_t;
import cn.suredoc.sdk.device.protocol.protobuf.utils.ProtobufUtils;
import lombok.extern.slf4j.Slf4j;

/**
 * Mio手环数据处理
 * 
 * @author grit
 *
 */
@Slf4j
public class MioBandHandler extends BaseMqttTest {

	// TODO cache
	private static final Map<String, List<LinkLayerData>> layerDataMap = Collections
			.synchronizedMap(new LinkedHashMap<>());
	// TODO cache
	private static final Map<String, List<FileChunkData>> fileChunkMap = Collections
			.synchronizedMap(new LinkedHashMap<>());
	// TODO cache
	private static final Map<String, FileSendTask> fileTaskMap = Collections.synchronizedMap(new LinkedHashMap<>());
	// TODO cache
	private static final Map<String, Integer> mtuMap = Collections.synchronizedMap(new LinkedHashMap<>());
	// TODO cache 最近活跃时间
	private static final Map<String, Long> latestActiveTimeMap = Collections.synchronizedMap(new LinkedHashMap<>());

	public MioBandHandler() {
		super.startMqtt(null);
	}

	private int getMtu(String mac) {
		Integer mtu = mtuMap.get(mac);
		return mtu == null ? 23 : mtu.intValue();
	}

	private void setMtu(String mac, int mtu) {
		mtuMap.put(mac, mtu);
	}

	private Long getLatestActiveTime(String mac) {
		Long activeTime = latestActiveTimeMap.get(mac);
		return activeTime == null ? null : activeTime;
	}

	private void updateActiveTime(String mac) {
		latestActiveTimeMap.put(mac, System.currentTimeMillis());
	}

	/**
	 * 处理连接事件
	 * 
	 * @param gatewayMac
	 * @param mac
	 */
	public void onConnected(String gatewayMac, String mac) {
		openNotify(gatewayMac, mac, MioBandCmd.OPEN_NOTIFY_WRITE_HANDLE);
		// mtu
		TransportLayerData mtuRequest = MioBandCmd.buildMtuRequest(0, 244);
		this.writeToMioBand(gatewayMac, mac, mtuRequest, 23);
	}

	/**
	 * 处理手环通知数据
	 * 
	 * @param gatewayMac
	 * @param miobandMac
	 * @param value
	 */
	public void handleMioBandNotifyData(String gatewayMac, String miobandMac, String value) {
		LinkLayerData linkLayerData = LinkLayerData.parseFromHex(value);
		if (linkLayerData == null) {
			return;
		}
		this.handleLinkLayerData(gatewayMac, miobandMac, linkLayerData);
	}

	/**
	 * 处理mioband链路层数据
	 * 
	 * @param gatewayMac
	 * @param miobandMac
	 * @param data
	 */
	public void handleLinkLayerData(String gatewayMac, String miobandMac, LinkLayerData data) {
		log.info("LinkLayerData:" + JsonUtils.toJson(data));
		if (data.getCtrlData().isFinish()) {
			TransportLayerData transportLayerData = null;
			if (data.getCtrlData().isFirst()) {
				// 未分包
				transportLayerData = TransportLayerData.parseFromLinkLayerData(Arrays.asList(data));
			} else {
				List<LinkLayerData> linkLayerData = getLinkLayerData(miobandMac);
				if (CollectionUtils.isEmpty(linkLayerData)) {
					// 丢包
					return;
				}
				// 清除缓存
				clearLinkLayerData(miobandMac);
				linkLayerData.add(data);
				transportLayerData = TransportLayerData.parseFromLinkLayerData(linkLayerData);
			}
			handleTransportLayerData(gatewayMac, miobandMac, transportLayerData);
		} else {
			addLinkLayerData(miobandMac, data);
		}
	}

	/**
	 * 处理mioband传输层数据
	 * 
	 * @param gatewayMac
	 * @param miobandMac
	 * @param transportLayerData
	 */
	public void handleTransportLayerData(String gatewayMac, String miobandMac, TransportLayerData transportLayerData) {
		CmdData cmdData = CmdData.parseFromByteArray(transportLayerData.getPayload());
		log.info("cmdData:" + JsonUtils.toJson(cmdData));
		// 事件上报
		boolean isEvent = cmdData.getCategory() == 1 && cmdData.getCmd() == 16;
		if (!isEvent) {
			// 设置为当前正在传输数据
			this.updateActiveTime(miobandMac);
		}
		int seq = 10;
		switch (cmdData.getCategory()) {
		case 0: {
			switch (cmdData.getCmd()) {
			case 1 + 0x80: {
				// mtu
				ConnectNegotiationParm_t mtuInfo = null;
				try {
					mtuInfo = ConnectNegotiationParm_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("mtu:" + mtuInfo.getMaxTransimissionUnit());
				// mtu：244
				setMtu(miobandMac, mtuInfo.getMaxTransimissionUnit());
				break;
			}
			case 3 + 0x80: {
				BindInfo_t bindInfo = null;
				try {
					bindInfo = BindInfo_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("isbond:{},account:{},mac:{}", bindInfo.getIsBond(), bindInfo.getAccount(),
						bindInfo.getMac().toStringUtf8());
				break;
			}
			case 4 + 0x80: {
				if (cmdData.getPayload() != null) {
					log.info("payload hex:" + HexUtils.toHex(cmdData.getPayload()));
					BindReqAck_t bindInfo = null;
					try {
						bindInfo = BindReqAck_t.parseFrom(cmdData.getPayload());
					} catch (InvalidProtocolBufferException e) {
						log.warn(e.getMessage());
						return;
					}
					log.info("bindReqAck:{},mac:{}", bindInfo.getBindReqAck(), miobandMac);
				}
				break;
			}
			// 绑定请求确认结果上报
			case 5: {
				BindConfirm_t bindConfirmInfo = null;
				try {
					bindConfirmInfo = BindConfirm_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("bindConfirm:{},mac:{}", bindConfirmInfo.getBindConfirm(), miobandMac);
				TransportLayerData bindConfirmResponse = MioBandCmd.buildBindConfirmResponse(seq++);
				this.writeToMioBand(gatewayMac, miobandMac, bindConfirmResponse, this.getMtu(miobandMac));
				sleep();				
				// 允许绑定
				if (bindConfirmInfo.getBindConfirm() == 1) {
					// 下发绑定结果
					TransportLayerData bindResultRequest = MioBandCmd.buildBindResultRequest(seq++, true, "");
					this.writeToMioBand(gatewayMac, miobandMac, bindResultRequest, this.getMtu(miobandMac));
				}
				break;
			}
			case 6 + 0x80: {
				log.info("app绑定结果同步:{}", miobandMac);
				break;
			}
			}
			break;
		}
		case 1: {
			switch (cmdData.getCmd()) {
			case 16: {
				// 事件上报
				EventDisc_t event = null;
				try {
					event = EventDisc_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("eventId:" + event.getEventID() + ",EventParaStr:" + event.getEventParaStr()
						+ ",EventParaUint:" + event.getEventParaUint() + ",unitbit:"
						+ Integer.toBinaryString(event.getEventParaUint()));
				Long latestActiveTime = this.getLatestActiveTime(miobandMac);
				if (latestActiveTime == null) {
					this.updateActiveTime(miobandMac);
				}
				// 超过60秒未传输其他指令数据，断开连接
				if (latestActiveTime != null && System.currentTimeMillis() - latestActiveTime > 60000) {
					log.info("超过60秒未传输其他指令数据，断开连接，网关:{},手环：{}", gatewayMac, miobandMac);
					disconnectBleDevice(gatewayMac, miobandMac);
				}
				break;
			}
			case 1 + 0x80: {
				// 读取设备时间响应
				Time_t time = null;
				try {
					time = Time_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("上次设置设备时间：" + time.getTimestamp() + "," + formatUtc(time.getTimestamp()) + ",Timezone:"
						+ time.getTimezone() + ",DateFormat:" + time.getDateFormat() + ",TimeFormat:"
						+ time.getTimeFormat() + ",TimezoneCity:" + time.getTimezoneCity());
				break;
			}
			case 2 + 0x80: {
				// 设置设备时间响应
				if (cmdData.getPayload() != null) {
					ErrorCode_t errorCode = null;
					try {
						errorCode = ErrorCode_t.parseFrom(cmdData.getPayload());
					} catch (InvalidProtocolBufferException e) {
						log.warn(e.getMessage());
						return;
					}
					log.info("设置设备时间响应：" + errorCode.getErrorCode());
				} else {
					log.info("设置设备时间成功");
				}
				break;
			}
			}
			break;
		}
		case 2: {
			switch (cmdData.getCmd()) {
			case 11 + 0x80: {
				// 日常数据记录
				if (cmdData.getPayload() != null) {
					ErrorCode_t errorCode = null;
					try {
						errorCode = ErrorCode_t.parseFrom(cmdData.getPayload());
					} catch (InvalidProtocolBufferException e) {
						log.warn(e.getMessage());
						return;
					}
					log.info("日常数据记录响应：" + errorCode.getErrorCode());
				}
				break;
			}
			case 12 + 0x80: {
				// 睡眠报告
				SleepReport_t sleepReport = null;
				try {
					sleepReport = SleepReport_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("【睡眠报告】深睡持续时间，单位分钟:" + sleepReport.getDeepSleep() + ",入睡时间戳:" + sleepReport.getFallSleep()
						+ ",入睡用时：" + sleepReport.getFallSleepSpend() + ",浅睡持续时间：" + sleepReport.getLightSleep()
						+ ",醒来时间戳：" + sleepReport.getSleepOut() + ",睡眠评级：" + sleepReport.getSleepGrade() + ",睡眠有效："
						+ sleepReport.getValid());
				if (sleepReport.getSleepDetail() != null) {
					log.info("睡眠详情：" + JsonUtils.toJson(sleepReport.getSleepDetail().toByteArray()));
				}
				break;
			}
			case 18 + 0x80: {
				// 压力值
				PressureStatusReport_t pressureStatus = null;
				try {
					pressureStatus = PressureStatusReport_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("【压力值】数量:" + pressureStatus.getPressureListCount());
				if (!CollectionUtils.isEmpty(pressureStatus.getPressureListList())) {
					pressureStatus.getPressureListList().stream().forEach(o -> {
						log.info("时间:" + formatUtc(o.getTimestamp()) + ",压力：" + o.getPressure());
					});
				}
				break;
			}
			}
			break;
		}
		case 3: {
			switch (cmdData.getCmd()) {
			case 7 + 0x80: {
				// 当前日常活动数值
				TodayActiveTotalGet_t todayActiveTotal = null;
				try {
					todayActiveTotal = TodayActiveTotalGet_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("【当前日常活动数值】UTC:" + todayActiveTotal.getDayUtc() + ",当天卡路里:" + todayActiveTotal.getDayCalorie()
						+ ",当天步数：" + todayActiveTotal.getDayStep());
				if (todayActiveTotal.getHourActiveData() != null) {
					log.info("当前小时卡路里:" + todayActiveTotal.getHourActiveData().getCalorie() + ",步数:"
							+ todayActiveTotal.getHourActiveData().getStep());
				}
				break;
			}
			case 8 + 0x80: {
				// 运动记录ID集合
				SportDescription_t sportDesc = null;
				try {
					sportDesc = SportDescription_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("【运动记录ID集合】StartTime:" + sportDesc.getStartTime() + ",EndTime:" + sportDesc.getEndTime()
						+ ",sportIds：" + sportDesc.getSportIdsList());
				if (sportDesc.getSportIdsList() != null) {
					for (String sportId : sportDesc.getSportIdsList()) {
						// TODO 判断是否已经上传过，上传过的可以不再重复拉取
						// 获取运动记录
						TransportLayerData getSportDetailFileRequest = MioBandCmd.buildGetSportDetailFileRequest(seq++,
								sportId);
						writeToMioBand(gatewayMac, miobandMac, getSportDetailFileRequest, getMtu(miobandMac));
					}
				}
				break;
			}
			case 10 + 0x80: {
				// 7天活动汇总
				if (cmdData.getPayload() != null) {
					ErrorCode_t errorCode = null;
					try {
						errorCode = ErrorCode_t.parseFrom(cmdData.getPayload());
					} catch (InvalidProtocolBufferException e) {
						log.warn(e.getMessage());
						return;
					}
					log.info("【7天活动汇总】响应：" + errorCode.getErrorCode());
				}
			}
				break;
			}
		}
		case 8:
			switch (cmdData.getCmd()) {
			case 3: {
				// 文件发送通知
				handleFileSendRequest(gatewayMac, miobandMac, transportLayerData, cmdData);
				break;
			}
			case 4: {
				// 文件块发送
				handleFileChunkSend(gatewayMac, miobandMac, transportLayerData, cmdData);
				break;
			}
			case 5: {
				// 文件发送结束
				handleFileSendComplete(gatewayMac, miobandMac, transportLayerData, cmdData);
				break;
			}
			case 6: {
				// 文件发送取消
				handleFileSendCancel(gatewayMac, miobandMac, transportLayerData, cmdData);
				break;
			}
			case 1 + 0x80: {
				// 获取文件列表响应
				if (cmdData.getPayload() != null) {
					GetFileListRsp_t fileListResponse = null;
					try {
						fileListResponse = GetFileListRsp_t.parseFrom(cmdData.getPayload());
					} catch (InvalidProtocolBufferException e) {
						log.warn(e.getMessage());
						return;
					}
					if (!CollectionUtils.isEmpty(fileListResponse.getFileListList())) {
						List<String> fileList = ProtobufUtils.toStringList(fileListResponse.getFileListList());
						log.info("【获取文件列表】：" + JsonUtils.toJson(fileList));
					}
				}
				break;
			}
			case 2 + 0x80: {
				// 获取文件响应
				ErrorCode_t errorCode = null;
				try {
					errorCode = ErrorCode_t.parseFrom(cmdData.getPayload());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					return;
				}
				log.info("获取文件响应：" + errorCode.getErrorCode());
				break;
			}
			}

			break;
		default:
			break;
		}
	}

	protected static void sleep() {
		try {
			Thread.sleep(500);
		} catch (InterruptedException e) {
			log.warn(e.getMessage());
		}
	}

	/**
	 * 拉取数据
	 * 
	 * @param gatewayMac
	 * @param miobandMac
	 * @param seq
	 * @param mtu
	 */
	public void pullData(String gatewayMac, String miobandMac, int seq, int mtu) {
		// 同步时间
		TransportLayerData setDeviceTimeRequest = MioBandCmd.buildSetDeviceTimeRequest(seq++,
				(int) (System.currentTimeMillis() / 1000), MioBandCmd.timezone(), "shanghai", 0, 0);
		boolean success = writeToMioBand(gatewayMac, miobandMac, setDeviceTimeRequest, mtu);
		log.info("同步时间：手环：{}，结果：{}", miobandMac, success);
		sleep();

		TransportLayerData getDeviceBatteryRequest = MioBandCmd.buildReadDeviceBatteryRequest(seq++);
		success = writeToMioBand(gatewayMac, miobandMac, getDeviceBatteryRequest, mtu);
		log.info("读取手环电量：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取日常活动数值
		TransportLayerData todayActiveTotalRequest = MioBandCmd.buildTodayActiveTotalRequest(seq++);
		success = writeToMioBand(gatewayMac, miobandMac, todayActiveTotalRequest, mtu);
		log.info("获取日常活动数值：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取日常心率
		TransportLayerData getHrRecordRequest = MioBandCmd.buildGetRecordDataRequest(seq++, 0, 0);
		success = writeToMioBand(gatewayMac, miobandMac, getHrRecordRequest, mtu);
		log.info("获取日常心率：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取血氧记录
		TransportLayerData getbloodOxygenRequest = MioBandCmd.buildGetRecordDataRequest(seq++, 1, 0);
		success = writeToMioBand(gatewayMac, miobandMac, getbloodOxygenRequest, mtu);
		log.info("获取血氧记录：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取睡眠记录
		TransportLayerData getSleepRecordDataRequest = MioBandCmd.buildGetRecordDataRequest(seq++, 2, 0);
		success = writeToMioBand(gatewayMac, miobandMac, getSleepRecordDataRequest, mtu);
		log.info("获取睡眠记录：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取日常活动状态
		TransportLayerData getTodayActiveAndStatusRequest = MioBandCmd.buildGetRecordDataRequest(seq++, 4, 0);
		success = writeToMioBand(gatewayMac, miobandMac, getTodayActiveAndStatusRequest, mtu);
		log.info("获取日常活动状态：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 读取压力值
		TransportLayerData getPressureStatusRequest = MioBandCmd.buildGetPressureStatusRequest(seq++, 0x01);
		success = writeToMioBand(gatewayMac, miobandMac, getPressureStatusRequest, mtu);
		log.info("读取压力值：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取7天活动历史汇总
		TransportLayerData getHistory7DayRequest = MioBandCmd.buildGetHistory7DayDataRequest(seq++);
		success = writeToMioBand(gatewayMac, miobandMac, getHistory7DayRequest, mtu);
		log.info("获取7天活动历史汇总：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 拉取最近7天的运动记录ID TODO 可根据需求修改开始时间
		int startTime = (int) (System.currentTimeMillis() / 1000) - 7 * 24 * 3600;
		int endTime = (int) (System.currentTimeMillis() / 1000);
		TransportLayerData getSportIdRequest = MioBandCmd.buildGetSportIdRequest(seq++, startTime, endTime);
		success = writeToMioBand(gatewayMac, miobandMac, getSportIdRequest, mtu);
		log.info("拉取运动记录ID：手环：{}，结果：{}", miobandMac, success);
		sleep();

		// 获取心率相关设置
		TransportLayerData getHrSwitchRequest = MioBandCmd.buildGetHrSwitchRequest(seq++);
		success = writeToMioBand(gatewayMac, miobandMac, getHrSwitchRequest, mtu);
		log.info("获取心率相关设置：手环：{}，结果：{}", miobandMac, success);

	}

	/**
	 * 拉取数据
	 * 
	 * @param gatewayMac
	 * @param miobandMac
	 */
	public void pullData(String gatewayMac, String miobandMac) {
		int seq = 0;
		int mtu = getMtu(miobandMac);
		this.pullData(gatewayMac, miobandMac, seq, mtu);
	}

	private void addFileTask(String mac, FileSendTask fileTask) {
		String fileTaskKey = mac + ":" + fileTask.getTaskId();
		fileTaskMap.put(fileTaskKey, fileTask);
	}

	private FileSendTask getFileTask(String mac, int taskId) {
		String fileTaskKey = mac + ":" + taskId;
		return fileTaskMap.get(fileTaskKey);
	}

	private String getFileChunkCacheKey(String mac, int taskId) {
		return mac + ":" + taskId;
	}

	private List<FileChunkData> getCachedFileChunkData(String mac, int taskId) {
		return fileChunkMap.get(getFileChunkCacheKey(mac, taskId));
	}

	private void setCachedFileChunkData(String mac, int taskId, List<FileChunkData> data) {
		fileChunkMap.put(getFileChunkCacheKey(mac, taskId), data);
	}

	private void clearCachedFileChunkData(String mac, int taskId) {
		fileChunkMap.remove(getFileChunkCacheKey(mac, taskId));
	}

	/**
	 * 文件发送通知
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param transportLayerData
	 * @param cmdData
	 */
	private void handleFileSendRequest(String gatewayMac, String mac, TransportLayerData transportLayerData,
			CmdData cmdData) {
		FileSendRequest_t sendRequest_t = null;
		try {
			sendRequest_t = FileSendRequest_t.parseFrom(cmdData.getPayload());
		} catch (InvalidProtocolBufferException e) {
			log.warn(e.getMessage());
			return;
		}
		log.info("【文件发送通知】taskId:" + sendRequest_t.getTaskId() + ",filename:" + sendRequest_t.getFilename() + ",size:"
				+ sendRequest_t.getFileSize() + ",type:" + sendRequest_t.getFileType());
		FileSendTask fileSendTask = FileSendTask.fromFileSendRequest(sendRequest_t);
		addFileTask(mac, fileSendTask);

		// 文件发送通知响应
		int receivedSize = 0;
		List<FileChunkData> cachedFileChunkData = getCachedFileChunkData(mac, sendRequest_t.getTaskId());
		if (!CollectionUtils.isEmpty(cachedFileChunkData)) {
			receivedSize = (int) cachedFileChunkData.stream()
					.collect(Collectors.summarizingInt(chunkData -> chunkData.getContent().length)).getSum();
		}
		TransportLayerData response = MioBandCmd.buildFileSendResponse(sendRequest_t.getTaskId(), receivedSize,
				transportLayerData.getSeq(), 1000000);
		writeToMioBand(gatewayMac, mac, response, getMtu(mac));
	}

	/**
	 * 文件块发送
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param transportLayerData
	 * @param cmdData
	 */
	private void handleFileChunkSend(String gatewayMac, String mac, TransportLayerData transportLayerData,
			CmdData cmdData) {
		FileChunkSendRequest chunkSendRequest = null;
		try {
			chunkSendRequest = FileChunkSendRequest.parseFrom(cmdData.getPayload());
		} catch (InvalidProtocolBufferException e) {
			log.warn(e.getMessage());
			return;
		}
		// 缓存文件块
		FileChunkData chunkData = new FileChunkData();
		chunkData.setContent(chunkSendRequest.getContent().toByteArray());
		chunkData.setIndex(chunkSendRequest.getIndex());
		chunkData.setTaskId(chunkSendRequest.getTaskId());
		log.info("【文件块发送】FileChunkData:" + JsonUtils.toJson(chunkData));
		if (chunkSendRequest.getIndex() == 0) {
			// 第一笔
			List<FileChunkData> list = new ArrayList<>();
			list.add(chunkData);
			setCachedFileChunkData(mac, chunkSendRequest.getTaskId(), list);
		} else {
			// 第N笔
			List<FileChunkData> list = getCachedFileChunkData(mac, chunkSendRequest.getTaskId());
			if (CollectionUtils.isEmpty(list)) {
				// 丢包，异常终止
				// 文件块发送响应
				TransportLayerData response = MioBandCmd.buildFileChunkSendResponse(chunkSendRequest.getTaskId(),
						transportLayerData.getSeq(), 1000008);
				writeToMioBand(gatewayMac, mac, response, getMtu(mac));
				return;
			}
			FileChunkData latest = list.get(list.size() - 1);
			if (latest.getIndex() != chunkData.getIndex() - 1) {
				// 丢包，异常终止
				// 文件块发送响应
				TransportLayerData response = MioBandCmd.buildFileChunkSendResponse(chunkSendRequest.getTaskId(),
						transportLayerData.getSeq(), 1000008);
				writeToMioBand(gatewayMac, mac, response, getMtu(mac));
				return;
			}
			list.add(chunkData);
			setCachedFileChunkData(mac, chunkSendRequest.getTaskId(), list);
		}
		// 文件块发送响应
		TransportLayerData response = MioBandCmd.buildFileChunkSendResponse(chunkSendRequest.getTaskId(),
				transportLayerData.getSeq(), 1000000);
		writeToMioBand(gatewayMac, mac, response, getMtu(mac));
	}

	/**
	 * 文件发送结束
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param transportLayerData
	 * @param cmdData
	 */
	private void handleFileSendComplete(String gatewayMac, String mac, TransportLayerData transportLayerData,
			CmdData cmdData) {
		FileSendComplete_t sendComplete = null;
		try {
			sendComplete = FileSendComplete_t.parseFrom(cmdData.getPayload());
		} catch (InvalidProtocolBufferException e) {
			log.warn(e.getMessage());
			return;
		}
		FileSendTask fileTask = getFileTask(mac, sendComplete.getTaskId());
		if (fileTask == null) {
			log.warn("未知文件传输任务：" + sendComplete.getTaskId());
			return;
		}
		List<FileChunkData> list = getCachedFileChunkData(mac, sendComplete.getTaskId());
		if (CollectionUtils.isEmpty(list)) {
			// 丢包，异常终止
			// 文件发送结束响应
			TransportLayerData response = MioBandCmd.buildFileSendCompleteResponse(sendComplete.getTaskId(),
					transportLayerData.getSeq(), 1000008);
			writeToMioBand(gatewayMac, mac, response, getMtu(mac));
			return;
		}
		// 清理缓存
		clearCachedFileChunkData(mac, sendComplete.getTaskId());

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		list.stream().forEach(chunkData -> {
			try {
				out.write(chunkData.getContent());
				out.flush();
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
		// 文件内容
		byte[] fileContent = out.toByteArray();

		// 文件发送结束响应
		TransportLayerData response = MioBandCmd.buildFileSendCompleteResponse(sendComplete.getTaskId(),
				transportLayerData.getSeq(), 1000000);
		// 简单心率文件路径
		String hrSimpleDataFile = null;
		// Detail文件路径
		String detailDataFile = null;
		// GPS文件路径
		String gpsDataFile = null;
		switch (fileTask.getFileType()) {
		case 1: {
			// 日志文件
//			String fileContentStr = null;
//			try {
//				fileContentStr = new String(fileContent, "UTF-8");
//			} catch (UnsupportedEncodingException e) {
//				return;
//			}
//			log.info("【日志文件】:" + fileContentStr);
			try {
				new File("logs").mkdirs();
				IOUtils.write(fileContent, new FileOutputStream(
						"logs/band-" + DateFormatUtils.format(new Date(), "yyyy-MM-dd_HH_mm_ss_SSS") + ".log"));
			} catch (Exception e) {
				log.warn(e.getMessage());
			}
			break;
		}
		case 3: {
			// 心率
			List<HrDataPacket_t> hrDataPacketFile = MioBandCmd.parseHrDataPacketFile(fileContent);
			if (!CollectionUtils.isEmpty(hrDataPacketFile)) {
				hrDataPacketFile.stream().forEach(o -> {
					log.info("【心率】开始时间：" + formatUtc(o.getStartTime()));
					log.info("时间间隔：" + o.getTimeInterval());
					log.info("可信度：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(o.getHrData().getReliability())));
					log.info("类型：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(o.getHrData().getType())));
					List<Integer> hrList = ProtobufUtils.toUnsignedIntegerList(o.getHrData().getHrValue());
					log.info("心率值：" + JsonUtils.toJson(hrList));
				});
			}
			break;
		}
		case 4: {
			// 血氧
			List<Spo2DataPacket_t> spo2DataFile = MioBandCmd.parseSpo2DataFile(fileContent);
			if (!CollectionUtils.isEmpty(spo2DataFile)) {
				spo2DataFile.stream().forEach(o -> {
					log.info("【血氧】开始时间：" + formatUtc(o.getStartTime()));
					log.info("时间间隔：" + o.getTimeInterval());
					if (o.getSpo2Data() != null) {
						log.info("血氧值：" + JsonUtils
								.toJson(ProtobufUtils.toUnsignedIntegerList(o.getSpo2Data().getSpo2Value1())));
					}
				});
			}
			break;
		}
		case 5: {
			// 睡眠报告
			List<SleepReport_t> sleepReportFile = MioBandCmd.parseSleepReportFile(fileContent);
			if (!CollectionUtils.isEmpty(sleepReportFile)) {
				sleepReportFile.stream().forEach(o -> {
					log.info("【睡眠报告】入睡时间：" + formatUtc(o.getFallSleep()) + ",醒来时间：" + formatUtc(o.getSleepOut())
							+ ",深睡持续时间：" + o.getDeepSleep() + ",浅睡持续时间：" + o.getLightSleep());
				});
			}
			break;
		}
		case 6: {
			// 运动报告
			String fileContentStr = null;
			try {
				fileContentStr = new String(fileContent, "UTF-8");
			} catch (UnsupportedEncodingException e) {
				return;
			}
			log.info("fileContent:" + fileContentStr);
			Type jsonType = JSONValidator.from(fileContentStr).getType();
			if (jsonType == null) {
				return;
			}
			JSONObject jsonObject = null;
			if (jsonType == Type.Object) {
				jsonObject = JSONObject.parseObject(fileContentStr);
				if (jsonObject != null && jsonObject.containsKey("hrSimpleDataFile")) {
					hrSimpleDataFile = jsonObject.getString("hrSimpleDataFile");
				}
				if (jsonObject != null && jsonObject.containsKey("detailDataFile")) {
					detailDataFile = jsonObject.getString("detailDataFile");
				}
				if (jsonObject != null && jsonObject.containsKey("gpsDataFile")) {
					gpsDataFile = jsonObject.getString("gpsDataFile");
				}
			}
			break;
		}
		case 7: {
			// 日常活动
			FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
			if (fileHeader.getFileType().startsWith("ACTIS")) {
				// 日常活动状态
				List<ActiveDataPacket_t> dayActiveDataList = MioBandCmd.parseActiveDataPacketFile(fileContent);
				if (!CollectionUtils.isEmpty(dayActiveDataList)) {
					dayActiveDataList.stream().forEach(o -> {
						log.info("【日常活动状态】时间间隔：" + o.getInterval());
						if (!CollectionUtils.isEmpty(o.getActiveDataList())) {
							o.getActiveDataList().stream().forEach(activeData -> {
								log.info("时间：" + formatUtc(activeData.getUtc()) + ",卡路里：" + activeData.getCalorie()
										+ ",步数：" + activeData.getStep());
							});
						}
					});
				}
			} else {
				List<DayActiveData_t> dayActiveDataList = MioBandCmd.parseDayActiveDataPacketFile(fileContent);
				if (!CollectionUtils.isEmpty(dayActiveDataList)) {
					dayActiveDataList.stream().forEach(o -> {
						log.info("【日常活动】时间：" + formatUtc(o.getDayUtc()) + ",卡路里：" + o.getDayCalorie() + ",步数："
								+ o.getDayStep());
					});
				}
			}
			break;
		}
		case 8: {
			// 运动心率文件
			List<Integer> hrList = new ArrayList<>();
			for (byte hr : fileContent) {
				hrList.add(Byte.toUnsignedInt(hr));
			}
			log.info("【运动心率】:" + JsonUtils.toJson(hrList));
			break;
		}
		case 12: {
			// 7天活动历史汇总
			List<History7DayData_t> history7DayFile = MioBandCmd.parseHistory7DayFile(fileContent);
			if (!CollectionUtils.isEmpty(history7DayFile)) {
				history7DayFile.stream().forEach(o -> {
					log.info("【7天活动历史汇总】时间：" + formatUtc(o.getDayUtc()) + ",卡路里：" + o.getDayCalorie() + ",步数："
							+ o.getDayStep());
				});
			}
			break;
		}
		case 13: {
			// 静息心率
			List<HrDataPacket_t> hrDataPacketFile = MioBandCmd.parseHrDataPacketFile(fileContent);
			if (!CollectionUtils.isEmpty(hrDataPacketFile)) {
				hrDataPacketFile.stream().forEach(o -> {
					log.info("【静息心率】开始时间：" + formatUtc(o.getStartTime()));
					log.info("时间间隔：" + o.getTimeInterval());
					log.info("可信度：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(o.getHrData().getReliability())));
					log.info("类型：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(o.getHrData().getType())));
					List<Integer> hrList = ProtobufUtils.toUnsignedIntegerList(o.getHrData().getHrValue());
					log.info("心率值：" + JsonUtils.toJson(hrList));
				});
			}
			break;
		}
		}
		// 回复设备
		writeToMioBand(gatewayMac, mac, response, getMtu(mac));
		int seq = 1;
		if (!StringUtils.isEmpty(hrSimpleDataFile)) {
			// 获取运动心率文件
			TransportLayerData getFileRequest = MioBandCmd.buildGetFileRequest(seq++, hrSimpleDataFile,
					FileType.运动心率文件.code());
			writeToMioBand(gatewayMac, mac, getFileRequest, getMtu(mac));
		}
		if (!StringUtils.isEmpty(detailDataFile)) {
			// 获取运动详情文件
			TransportLayerData getFileRequest = MioBandCmd.buildGetFileRequest(seq++, detailDataFile,
					FileType.运动报告文件.code());
			writeToMioBand(gatewayMac, mac, getFileRequest, getMtu(mac));
		}
		if (!StringUtils.isEmpty(gpsDataFile)) {
			// 获取GPS轨迹文件
			TransportLayerData getFileRequest = MioBandCmd.buildGetFileRequest(seq++, gpsDataFile,
					FileType.运动报告文件.code());
			writeToMioBand(gatewayMac, mac, getFileRequest, getMtu(mac));
		}

	}

	/**
	 * 文件发送取消
	 * 
	 * @param gatewayMac
	 * @param mac
	 * @param transportLayerData
	 * @param cmdData
	 */
	private void handleFileSendCancel(String gatewayMac, String mac, TransportLayerData transportLayerData,
			CmdData cmdData) {
		FileSendCancel_t sendCancel = null;
		try {
			sendCancel = FileSendCancel_t.parseFrom(cmdData.getPayload());
		} catch (InvalidProtocolBufferException e) {
			log.warn(e.getMessage());
			return;
		}
		clearCachedFileChunkData(mac, sendCancel.getTaskId());
		// 文件发送取消响应
		TransportLayerData response = MioBandCmd.buildFileSendCompleteResponse(sendCancel.getTaskId(),
				transportLayerData.getSeq(), 1000000);
		writeToMioBand(gatewayMac, mac, response, getMtu(mac));
	}

	/**
	 * 缓存的链路层数据
	 * 
	 * @param mac
	 */
	public List<LinkLayerData> getLinkLayerData(String mac) {
		return layerDataMap.get(mac);
	}

	/**
	 * 清除缓存的链路层数据
	 * 
	 * @param mac
	 */
	private void clearLinkLayerData(String mac) {
		layerDataMap.remove(mac);
	}

	/**
	 * 缓存链路层数据
	 * 
	 * @param mac
	 * @param data
	 */
	public void addLinkLayerData(String mac, LinkLayerData data) {
		List<LinkLayerData> list = null;
		if (data.getCtrlData().isFirst()) {
			list = new ArrayList<>();
		} else {
			list = getLinkLayerData(mac);
			if (CollectionUtils.isEmpty(list)) {
				// 丢包，异常终止
				return;
			}
			LinkLayerData latest = list.get(list.size() - 1);
			if (latest.getSeq() != data.getSeq() - 1) {
				// 丢包，异常终止
				return;
			}
		}
		list.add(data);
		layerDataMap.put(mac, list);
	}

	private String formatUtc(int utc) {
		return DateFormatUtils.format(new Date(Long.valueOf(utc) * 1000), "yyyy-MM-dd HH:mm:ss");
	}

	/**
	 * 通过基站下发数据给已连接的MioBand手环
	 * 
	 * @param gatewayMac         基站MAC
	 * @param mac                蓝牙设备MAC
	 * @param transportLayerData 要下发的数据
	 * @param mtu
	 * @return
	 */
	public boolean writeToMioBand(String gatewayMac, String miobandMac, TransportLayerData transportLayerData,
			int mtu) {
		List<LinkLayerData> linkLayerDataList = transportLayerData.toLinkLayerData(mtu);
		for (LinkLayerData linkLayerData : linkLayerDataList) {
			boolean success = this.writeToMioBand(gatewayMac, miobandMac, linkLayerData.toHex());
			if (!success) {
				return false;
			}
			try {
				Thread.sleep(100);
			} catch (InterruptedException e) {
				return false;
			}
		}
		return true;
	}

	/**
	 * 通过基站下发十六进制数据给已连接的MioBand手环
	 * 
	 * @param gatewayMac 基站MAC
	 * @param miobandMac 蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return
	 */
	public boolean writeToMioBand(String gatewayMac, String miobandMac, String hex) {
		return writeHex(gatewayMac, miobandMac, MioBandCmd.MAIN_SERVICE_UUID, MioBandCmd.MAIN_WRITE_CHARACTERISTIC_UUID,
				hex, true);
	}

	/**
	 * 连接Mio Band手环
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        Mio Band手环MAC
	 */
	public boolean connectMioBand(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "random");
		return connectBleDevice(gatewayMac, mac, options);
	}

}
