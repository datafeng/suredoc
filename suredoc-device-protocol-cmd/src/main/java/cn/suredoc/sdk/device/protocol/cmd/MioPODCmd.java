package cn.suredoc.sdk.device.protocol.cmd;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import cn.hutool.core.io.checksum.CRC16;
import cn.hutool.core.io.checksum.crc16.CRC16XModem;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.HexUtil;
import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * MioPOD指令
 * 
 * @author grit
 *
 */
public class MioPODCmd {
	// 随机数
	private static final String RANDOM_STR = "123456";
	public static final String SERVICE_UUID = "0000a601-0000-1000-8000-00805f9b34fb";
	// handle
	// GET 写入handle=49,响应数据handle=51
	public static final int GET_WRITE_HANDLE = 49;
	public static final String GET_WRITE_UUID = "0000a623-0000-1000-8000-00805f9b34fb";

	public static final int GET_OPEN_NOTIFY_WRITE_HANDLE = 52;
	public static final int GET_NOTIFY_HANDLE = 51;
	public static final String GET_NOTIFY_UUID = "0000a620-0000-1000-8000-00805f9b34fb";

	// POST 写入handle=54,响应数据handle=56
	public static final int POST_WRITE_HANDLE = 54;
	public static final String POST_WRITE_UUID = "0000a624-0000-1000-8000-00805f9b34fb";

	public static final int POST_OPEN_NOTIFY_WRITE_HANDLE = 57;
	public static final int POST_NOTIFY_HANDLE = 56;
	public static final String POST_NOTIFY_UUID = "0000a621-0000-1000-8000-00805f9b34fb";

	// PUSH 写入handle=59，响应数据handle=61
	public static final int PUSH_WRITE_HANDLE = 59;
	public static final String PUSH_WRITE_UUID = "0000a625-0000-1000-8000-00805f9b34fb";

	public static final int PUSH_OPEN_NOTIFY_WRITE_HANDLE = 62;
	public static final int PUSH_NOTIFY_HANDLE = 61;
	public static final String PUSH_NOTIFY_UUID = "0000a622-0000-1000-8000-00805f9b34fb";
	/**
	 * 配对/验证/断开连接
	 */
	public static final int PAIR_CMD = 80;
	/**
	 * 实时心率
	 */
	public static final int REAL_TIME_DATA_CMD = 81;
	/**
	 * 静息心率实时数据
	 */
	public static final int RESTING_DATA_CMD = 82;
	/**
	 * 静息心率记录
	 */
	public static final int RHR_RECORD_CMD = 83;
	/**
	 * 每天运动数据统计
	 */
	public static final int DAY_STATISTIC_CMD = 84;
	/**
	 * 单次运动数据统计
	 */
	public static final int WORKOUT_STATISTIC_CMD = 85;
	/**
	 * 运动记录
	 */
	public static final int RECORD_INFO_CMD = 86;
	/**
	 * 同步记录进度指示
	 */
	public static final int SYN_RECORD_PROGRESS_CMD = 87;
	/**
	 * 同步信息指令
	 */
	public static final int SYN_INFO_CMD = 88;
	/**
	 * 震动提醒设置
	 */
	public static final int SHAKE_SETTING_CMD = 89;
	/**
	 * 设备信息
	 */
	public static final int DEVICE_INFO_CMD = 90;

	/**
	 * 验证指令，格式1
	 * 
	 * @param sid 会话ID，取值范围0~3
	 * @return 验证指令
	 */
	public static String identification(int sid) {
		return identification(sid, RANDOM_STR);
	}

	/**
	 * 验证指令，格式1
	 * 
	 * @param sid       会话ID，取值范围0~3
	 * @param randomStr 随机数
	 * @return 验证指令
	 */
	public static String identification(int sid, String randomStr) {
		validateSid(sid);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.MasterReq.Builder builder = MioPODPB.MasterReq
				.newBuilder();
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request request = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request.IDENTIFICATION;
		builder.setRequest(request);
		builder.setRandM(randomStr);
		RequestOrAckData data = new RequestOrAckData();
		data.setOid(PAIR_CMD);
		data.setSid(sid);
		data.setStatus(RequestOrAckData.START_STATUS);
		data.setBlob(builder.build().toByteArray());
		return data.toHex();
	}

	/**
	 * 配对指令，格式1
	 * 
	 * @param sid 会话ID，取值范围0~3
	 * @return 配对指令
	 */
	public static String pair(int sid) {
		return pair(sid, RANDOM_STR);
	}

	/**
	 * 配对指令，格式1
	 * 
	 * @param sid       会话ID，取值范围0~3
	 * @param randomStr 随机数
	 * @return 配对指令
	 */
	public static String pair(int sid, String randomStr) {
		validateSid(sid);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.MasterReq.Builder builder = MioPODPB.MasterReq
				.newBuilder();
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request request = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request.PAIR;
		builder.setRequest(request);
		builder.setRandM(randomStr);
		RequestOrAckData data = new RequestOrAckData();
		data.setOid(PAIR_CMD);
		data.setSid(sid);
		data.setStatus(RequestOrAckData.START_STATUS);
		data.setBlob(builder.build().toByteArray());
		return data.toHex();
	}

	/**
	 * 断开连接指令，格式1
	 * 
	 * @param sid 会话ID，取值范围0~3
	 * @return 断开连接指令
	 */
	public static String disconnect(int sid) {
		return disconnect(sid, RANDOM_STR);
	}

	/**
	 * 断开连接指令，格式1
	 * 
	 * @param sid       会话ID，取值范围0~3
	 * @param randomStr 随机数
	 * @return 断开连接指令
	 */
	public static String disconnect(int sid, String randomStr) {
		validateSid(sid);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.MasterReq.Builder builder = MioPODPB.MasterReq
				.newBuilder();
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request request = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Request.DISCONNECT;
		builder.setRequest(request);
		builder.setRandM(randomStr);
		RequestOrAckData data = new RequestOrAckData();
		data.setOid(PAIR_CMD);
		data.setSid(sid);
		data.setStatus(RequestOrAckData.START_STATUS);
		data.setBlob(builder.build().toByteArray());
		return data.toHex();
	}

	/**
	 * 获取设备信息，格式1
	 * 
	 * @param sid 会话ID，取值范围0~3
	 * @return 获取设备信息指令
	 */
	public static String getDeviceInfo(int sid) {
		validateSid(sid);
		RequestOrAckData data = new RequestOrAckData();
		data.setOid(DEVICE_INFO_CMD);
		data.setSid(sid);
		data.setStatus(RequestOrAckData.START_STATUS);
		return data.toHex();
	}

	public static int timezone() {
		Calendar calendar = Calendar.getInstance();
		return (calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)) / (60 * 1000);
	}

	private static void validateSid(int sid) {
		if (sid < 0 || sid > 3) {
			throw new RuntimeException("sid is invalid");
		}
	}

	/**
	 * 同步信息指令，格式2
	 * 
	 * @param sid 会话ID
	 * @return 同步信息指令
	 */
	public static List<BlobData> syncInfo(int sid) {
		validateSid(sid);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.SynInfo.Builder builder = MioPODPB.SynInfo.newBuilder();
		builder.setUtc((int) (System.currentTimeMillis() / 1000));
		builder.setTimeZone(MioPODCmd.timezone());
		builder.setImMethod(cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.IMMethod.IM_METHOD_HR_RESERVE);
		builder.setWarningHr(190);
		builder.setRestingHr(55);
		builder.setWorkoutThreshold(1);
		builder.addZoneValue(135);
		builder.addZoneValue(168);
		builder.addZoneValue(183);
		builder.addZoneValue(190);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.UserInfo.Builder userBuilder = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.UserInfo
				.newBuilder();
		userBuilder.setAge(30);
		userBuilder.setGender(cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Gender.MALE);
		userBuilder.setHeight(170);
		userBuilder.setWeight(65);
		builder.setUser(userBuilder.build());
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.TargetInfo.Builder targetInfoBuilder = MioPODPB.TargetInfo
				.newBuilder();
		targetInfoBuilder.setWorkoutCalorie(5);
		targetInfoBuilder.setDayCalorie(10);
		targetInfoBuilder.setIntensityMinutes(1);
		builder.setTarget(targetInfoBuilder.build());
		byte[] blobBytes = builder.build().toByteArray();
		return splitBlobData(blobBytes, sid, SYN_INFO_CMD);
	}

	/**
	 * 同步信息指令，格式2
	 * 
	 * @param sid      会话ID
	 * @param syncInfo 要同步的信息
	 * 
	 * @return 同步信息指令
	 */
	public static List<BlobData> syncInfo(int sid, SyncInfo syncInfo) {
		validateSid(sid);
		// 基本信息
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.SynInfo.Builder builder = MioPODPB.SynInfo.newBuilder();
		builder.setUtc(syncInfo.getUtc());
		builder.setTimeZone(syncInfo.getTimeZone());
		builder.setImMethod(syncInfo.getImMethod());
		builder.setWarningHr(syncInfo.getWarningHr());
		builder.setRestingHr(syncInfo.getRestingHr());
		builder.setWorkoutThreshold(syncInfo.getWorkoutThreshold());
		if (!CollectionUtils.isEmpty(syncInfo.getZoneValueList())) {
			syncInfo.getZoneValueList().stream().forEach(zoneValue -> {
				builder.addZoneValue(zoneValue);
			});
		}
		// 用户信息
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.UserInfo.Builder userBuilder = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.UserInfo
				.newBuilder();
		userBuilder.setAge(syncInfo.getUserInfo().getAge());
		userBuilder.setGender(syncInfo.getUserInfo().getGender());
		userBuilder.setHeight(syncInfo.getUserInfo().getHeight());
		userBuilder.setWeight(syncInfo.getUserInfo().getWeight());
		builder.setUser(userBuilder.build());
		// 目标
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.TargetInfo.Builder targetInfoBuilder = MioPODPB.TargetInfo
				.newBuilder();
		targetInfoBuilder.setWorkoutCalorie(syncInfo.getTargetInfo().getWorkoutCalorie());
		targetInfoBuilder.setDayCalorie(syncInfo.getTargetInfo().getDayCalorie());
		targetInfoBuilder.setIntensityMinutes(syncInfo.getTargetInfo().getIntensityMinutes());
		builder.setTarget(targetInfoBuilder.build());
		byte[] blobBytes = builder.build().toByteArray();
		return splitBlobData(blobBytes, sid, SYN_INFO_CMD);
	}

	@Setter
	@Getter
	public static class SyncInfo implements Serializable {
		private static final long serialVersionUID = 5343070833162956142L;
		/**
		 * 当前时间戳，单位：秒
		 */
		private int utc = (int) (System.currentTimeMillis() / 1000);
		/**
		 * 时区，单位：分钟
		 */
		private int timeZone = timezone();
		/**
		 * intensity minutes 计算方法
		 */
		private cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.IMMethod imMethod = cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.IMMethod.IM_METHOD_HR_RESERVE;
		/**
		 * 预警心率 (超过该心率值时警示用户)
		 */
		private int warningHr;
		/**
		 * 静息心率 (用于计算intensity minutes)
		 */
		private int restingHr;
		/**
		 * 有效运动的时长阈值，当运动时长(不包括暂停时间)超过该设置时，才认为有效且记录，单位: 分钟。
		 */
		private int workoutThreshold;
		/**
		 * Zone区间值，4值时代表3区间，6值时代表5区间，其中zone_value[0]=min
		 */
		private List<Integer> zoneValueList;
		/**
		 * 用户信息
		 */
		private UserInfo userInfo = new UserInfo();
		/**
		 * 目标信息
		 */
		private TargetInfo targetInfo = new TargetInfo();

		@Setter
		@Getter
		public static class UserInfo implements Serializable {
			private static final long serialVersionUID = 3421289598958495470L;
			/**
			 * 年龄
			 */
			private int age;
			/**
			 * 性别
			 */
			private cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.Gender gender;
			/**
			 * 身高，单位cm
			 */
			private float height;
			/**
			 * 体重，单位kg
			 */
			private float weight;
		}

		@Setter
		@Getter
		public static class TargetInfo implements Serializable {

			private static final long serialVersionUID = 2193881010600384544L;
			/**
			 * 当次运动的卡路里目标值
			 */
			private int workoutCalorie;
			/**
			 * 当天卡路里目标值
			 */
			private int dayCalorie;
			/**
			 * 中高强度运动时间
			 */
			private int intensityMinutes;
		}
	}

	/**
	 * 震动提醒设置指令，格式2
	 * 
	 * @param sid    会话ID
	 * @param enable 启用
	 * @return 震动提醒设置指令
	 */
	public static List<BlobData> shakeSetting(int sid, boolean enable) {
		validateSid(sid);
		cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.ShakeSetting.Builder builder = MioPODPB.ShakeSetting
				.newBuilder();
		builder.setBDayCalorie(enable);
		builder.setBIntensityMinutes(enable);
		builder.setBWorkoutCalorie(enable);
		builder.setBZone3(enable);
		byte[] blobBytes = builder.build().toByteArray();
		return splitBlobData(blobBytes, sid, SHAKE_SETTING_CMD);
	}

	/**
	 * 分割blob数据块
	 * 
	 * @param blobBytes 要分割的数据块
	 * @param sid       会话ID
	 * @param oid       对象ID
	 * @return blob数据块
	 */
	public static List<BlobData> splitBlobData(byte[] blobBytes, int sid, int oid) {
		// 计算crc16
		long crc16 = crc16(blobBytes);
		byte[] fullBytes = Arrays.copyOf(blobBytes, blobBytes.length + 2);
		byte[] crc16Arr = HexUtil.decodeHex(StringUtils.leftPad(HexUtil.toHex(crc16), 4, "0"));
		// 小端
		fullBytes[fullBytes.length - 2] = crc16Arr.length == 2 ? crc16Arr[1] : 0;
		fullBytes[fullBytes.length - 1] = crc16Arr[0];
		byte[][] blobBytesArray = null;
		if (fullBytes.length > 18) {
			blobBytesArray = ArrayUtil.split(fullBytes, 18);
		} else {
			blobBytesArray = new byte[1][];
			blobBytesArray[0] = fullBytes;
		}
		List<BlobData> result = new ArrayList<>();
		for (int x = 0; x < blobBytesArray.length; x++) {
			BlobData blobData = new BlobData();
			blobData.setFirst(x == 0);
			blobData.setFinish(x == blobBytesArray.length - 1);
			blobData.setBlob(blobBytesArray[x]);
			blobData.setType(0);
			blobData.setOid(oid);
			blobData.setSeq(x);
			blobData.setSid(sid);
			result.add(blobData);
		}
		return result;
	}

	/**
	 * 计算CRC16
	 * 
	 * @param bytes 字节流
	 * @return CRC16
	 */
	public static long crc16(byte[] bytes) {
		CRC16 crc16 = new CRC16(new CRC16XModem());
		crc16.update(bytes, 0, bytes.length);
		return crc16.getValue();
	}

	/**
	 * 格式2 Blob传输
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class BlobData extends MioPODData {
		private static final long serialVersionUID = -2013884043335979364L;
		private boolean first;// 对象访问开始标记，第一条消息标识
		private boolean finish;// 对象传输完成标识
		private int type;// 消息类型，1：流式，0：blob

		/**
		 * 十六进制数据
		 * 
		 * @return 十六进制数据
		 */
		public String toHex() {
			ByteBuf buf = null;
			String hex = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				StringBuilder fBuilder = new StringBuilder();
				fBuilder.append(this.isFirst() ? "1" : "0");// 第1条为1
				fBuilder.append(this.isFinish() ? "0" : "1");// 1：未完成，0：已完成
				fBuilder.append("0");// 1为流式，0为blob
				fBuilder.append(StringUtils.leftPad(Integer.toBinaryString(this.getSid()), 2, "0"));// sid
				fBuilder.append("000");// 预留

				buf.writeByte(Integer.parseInt(fBuilder.toString(), 2));
				buf.writeByte(this.isFirst() ? this.getOid() : this.getSeq());
				if (this.getBlob() != null) {
					buf.writeBytes(this.getBlob());
				}
				hex = ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException("blobData is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
			return hex;
		}

		/**
		 * 解析格式2 Blob传输
		 * 
		 * @param hex 十六进制数据
		 * @return Blob传输对象
		 */
		public static BlobData parseFromHex(String hex) {
			if (StringUtils.isEmpty(hex) || hex.length() < 6) {
				throw new RuntimeException("hex is invalid");
			}
			String first8bit = StringUtils.leftPad(Integer.toBinaryString(HexUtil.hexToInt(hex.substring(0, 2))), 8,
					"0");
			BlobData blobData = new BlobData();
			blobData.setFirst("1".equals(first8bit.substring(0, 1)));
			blobData.setFinish("0".equals(first8bit.substring(1, 2)));
			blobData.setType(Integer.parseInt(first8bit.substring(2, 3), 2));
			blobData.setSid(Integer.parseInt(first8bit.substring(3, 5), 2));
			String oidOrSeq = hex.substring(2, 4);
			if (blobData.isFirst()) {
				blobData.setOid(HexUtil.hexToInt(oidOrSeq));
			} else {
				blobData.setSeq(HexUtil.hexToInt(oidOrSeq));
			}
			blobData.setBlob(HexUtil.decodeHex(hex.substring(4)));
			return blobData;
		}
	}

	/**
	 * 格式1 启动或反馈
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class RequestOrAckData extends MioPODData {
		private static final long serialVersionUID = -5001000163888789719L;
		private int status;// 状态，1：开始，2：进行中，3：异常终结
		/**
		 * 状态：开始
		 */
		public static final int START_STATUS = 1;
		/**
		 * 状态：进行中
		 */
		public static final int ING_STATUS = 2;
		/**
		 * 状态：异常终结
		 */
		public static final int ERROR_STATUS = 3;

		/**
		 * 生成格式1十六进制数据
		 * 
		 * @return 十六进制数据
		 */
		public String toHex() {
			StringBuilder sb = new StringBuilder();
			sb.append(StringUtils.leftPad(HexUtil.toHex(this.getOid()), 2, "0"));
			StringBuilder secondByteBuilder = new StringBuilder();
			secondByteBuilder.append("0000");// 预留
			secondByteBuilder.append(StringUtils.leftPad(Integer.toBinaryString(this.getSid()), 2, "0"));
			secondByteBuilder.append(StringUtils.leftPad(Integer.toBinaryString(this.getStatus()), 2, "0"));
			sb.append(StringUtils.leftPad(HexUtil.toHex(Integer.parseInt(secondByteBuilder.toString(), 2)), 2, "0"));
			switch (this.getStatus()) {
			case 1:
				if (this.getBlob() != null) {
					sb.append(HexUtil.encodeHexStr(this.getBlob()));
				}
				break;
			case 2:
				sb.append(StringUtils.leftPad(HexUtil.toHex(this.getSeq()), 2, "0"));
				break;
			case 3:
				sb.append(StringUtils.leftPad(HexUtil.toHex(this.getCode()), 2, "0"));
				break;
			default:
				throw new RuntimeException("status is invalid");
			}
			return sb.toString();
		}

		/**
		 * 解析格式1
		 * 
		 * @param hex 十六进制数据
		 * @return 启动或反馈对象
		 */
		public static RequestOrAckData parseFromHex(String hex) {
			if (StringUtils.isEmpty(hex) || hex.length() < 6) {
				throw new RuntimeException("hex is invalid");
			}
			String first8bit = StringUtils.leftPad(Integer.toBinaryString(HexUtil.hexToInt(hex.substring(2, 4))), 8,
					"0");
			RequestOrAckData blobData = new RequestOrAckData();
			blobData.setOid(HexUtil.hexToInt(hex.substring(0, 2)));
			blobData.setSid(Integer.parseInt(first8bit.substring(4, 6), 2));
			blobData.setStatus(Integer.parseInt(first8bit.substring(6, 8), 2));
			if (blobData.getStatus() == RequestOrAckData.START_STATUS) {
				blobData.setBlob(HexUtil.decodeHex(hex.substring(4)));
			} else if (blobData.getStatus() == RequestOrAckData.ING_STATUS) {
				blobData.setSeq(HexUtil.hexToInt(hex.substring(4, 6)));
			} else if (blobData.getStatus() == RequestOrAckData.ERROR_STATUS) {
				blobData.setCode(HexUtil.hexToInt(hex.substring(4, 6)));
			}
			return blobData;
		}

	}

	@Setter
	@Getter
	public static class MioPODData implements Serializable {
		private static final long serialVersionUID = 4406005041706931941L;
		private int oid;// 对象ID
		private int sid;// 会话ID
		private int code;// 错误码
		private int seq;// SEQ
		private byte[] blob;// 对象内容数据块
	}

}
