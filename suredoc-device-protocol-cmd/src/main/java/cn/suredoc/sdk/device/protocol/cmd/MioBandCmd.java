package cn.suredoc.sdk.device.protocol.cmd;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;

import cn.hutool.core.date.CalendarUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.CrcUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ActiveDataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindReq_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindReq_t.Builder;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindResult_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ConnectNegotiationParm_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.DayActiveData_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileChunkSendResponse;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendComplete_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendResponse;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.GetFileListReq_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.GetFileRequest_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.History7DayData_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.HrDataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.PressureStatusReq_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.RecordData_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.SleepReport_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.Spo2DataPacket_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.SportDescription_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.SportDetail_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.Time_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.UnbindReq_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.UserInfo_t;
import cn.suredoc.sdk.device.protocol.protobuf.utils.ProtobufUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * Mio手环指令
 * 
 * @author grit
 *
 */
@Slf4j
public class MioBandCmd {
	/**
	 * 主服务UUID
	 */
	public static final String MAIN_SERVICE_UUID = "0000ac00-0000-1000-8000-00805f9b34fb";
	/**
	 * 写入数据主通道：write without response
	 */
	public static final String MAIN_WRITE_CHARACTERISTIC_UUID = "0000ac31-0000-1000-8000-00805f9b34fb";
	/**
	 * 手环数据通知通道：notify
	 */
	public static final String NOTIFY_CHARACTERISTIC_UUID = "0000ac21-0000-1000-8000-00805f9b34fb";
	/**
	 * 写入OTA指令数据通道：write response
	 */
	public static final String OTA_CMD_WRITE_CHARACTERISTIC_UUID = "0000a702-0000-1000-8000-00805f9b34fb";
	/**
	 * 写入OTA文件数据通道：write without response
	 */
	public static final String OTA_FILE_WRITE_CHARACTERISTIC_UUID = "0000a703-0000-1000-8000-00805f9b34fb";
	/**
	 * OTA数据通知通道：indicate
	 */
	public static final String OTA_INDICATION_CHARACTERISTIC_UUID = "0000a701-0000-1000-8000-00805f9b34fb";
	// 对应写入数据主通道
	public static final int WRITE_HANDLE = 127;
	// 对应手环数据通知通道
	public static final int NOTIFY_HANDLE = 129;
	// 订阅数据
	public static final int OPEN_NOTIFY_WRITE_HANDLE = NOTIFY_HANDLE + 1;
	// 对应OTA数据通知通道
	public static final int OTA_INDICATION_HANDLE = 157;
	// 对应写入OTA指令数据通道
	public static final int OTA_CMD_WRITE_HANDLE = 160;
	// 对应写入OTA文件数据通道
	public static final int OTA_FILE_WRITE_HANDLE = 162;

	/**
	 * 文件类型
	 * 
	 * @author grit
	 *
	 */
	public enum FileType {
		无效(0),

		log文件(1),

		表盘文件(2),

		心率记录文件(3),

		血氧记录文件(4),

		睡眠记录文件(5),

		运动报告文件(6),

		日常活动文件(7),

		运动心率文件(8),

		七天活动历史汇总(12),

		静息心率(13);

		int code;

		FileType(int code) {
			this.code = code;
		}

		public Integer code() {
			return this.code;
		}
	}

	/**
	 * OTA命令数据
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class OtaCmdData implements Serializable {

		private static final long serialVersionUID = -8021490359836451143L;
		private int cmd;
		private byte[] payload;

		@Setter
		@Getter
		public static class OtaCmdResponse implements Serializable {

			private static final long serialVersionUID = -8021490359836451143L;
			// Dev针对响应的App下行CmdId
			private int rspCmd;
			// 0x00/Success 允许OTA升级下载
			// 0x02/ErrVersion 1、版本不符，拒绝升级下载本OtaFile
			// 2、OtaFile无效
			// 3、App提示用户进行操作选择
			// 0x04/ErrNoMem 1、内存异常/不足
			// 2、App控制重新开始OTA流程
			// 其他 1、异常错误, 见“RspCode定义”
			// 2、App控制重新开始OTA流程
			private int rspCode;
		}

		@Setter
		@Getter
		public static class OtaCmdResponse0x02 extends OtaCmdResponse {

			private static final long serialVersionUID = -7331574030626639466L;
			// 1、新协议兼容；重定义该字段值为App每帧发送的数据量；单位：Byte。
			// 2、Dev端获取到当前连接的MTU值填充该字段。
			// 3、若该值<=20；App按照BLE 4.0标准，20Byte/帧，下发数据块。
			// 4、若20<该值<=255；App按照设定大小/帧，下发数据块帧。
			// 本字段 x u8CntFrmBufBlock字段 = Dev端数据块缓存能力大小。
			private int maxFrmPerInter;
			// 1、Dev端能缓冲的数据帧数
			// 2、间接指定Dev端数据Buf大小=缓冲帧数x单帧数据最大长度
			// 单帧数据长度默认20Byte；由u8MaxFrmPerInter字段指定
			private int cntFrmBufBlock;
			// 1、下载的起始偏移量；单位：Byte。
			// 2、仅用于App端核算下载进度；不参与实际文件数据读取。
			// 3、次进度核算方式只适用于LsOtaV1。
			// LsOtaV2的进度核算由Dev上行数据块响应中进度百分比字段控制。
			private long offsetDnldStart;
			// 1、当前下载偏移量；单位：Byte。
			// 2、当“当前偏移量”=“起始偏移量”+“下载总大小”时；App端需直接跳转到下发0x04（通知校验）指令，促使Dev端校验已下载的文件
			// V2.9开始ota进度由“数据块响应”中附加“下载进度百分比”字段决定。不再由文件偏移量来计算进度信息。
			private long offsetDnldCurrent;
			// 需要下载的总大小；单位：Byte。
			private long sizeNeedDnld;
		}

		@Setter
		@Getter
		public static class OtaCmdResponse0x03 extends OtaCmdResponse {

			private static final long serialVersionUID = -7331574030626639466L;
			// 1、下个数据块的偏移量；单位：Byte
			// 若Dev端需求的所有数据完全接收完成；可使用0xFFFFFFFF（或其他超过OtaFile大小的值）促使App下发“固件校验通知（0x04）”指令，以提前完成OTA升级过程。
			private long offsetNextBlock;
			// 百分比数值范围0--10000；进度为0.01%
			private int percentDnlded;
		}

		/**
		 * 下行数据块发送完成通知
		 * 
		 * @author grit
		 *
		 */
		@Setter
		@Getter
		public static class OtaCmdRequest0x03 extends OtaCmdData {

			private static final long serialVersionUID = 3814267092701786192L;
			// 已发送的数据块大小；单位：Byte。
			private long sizeTxedData;
			// 1、已发送的数据块的Crc32值。
			// 使用LS自定义CRC32参数。
			private long crcTxedData;
			// 1、已发送数据在整个OtaFile的偏移量。
			// 应该等同上次Dev上行块数据响应指令中的u32OffsetNextBlock。
			private long offsetCurrent;

			@Override
			public int getCmd() {
				return 0x03;
			}

			@Override
			public byte[] getPayload() {
				ByteBuf buf = null;
				try {
					buf = ByteBufUtils.getDefaultByteBuf();
					buf.writeInt((int) this.getSizeTxedData());
					buf.writeInt((int) this.getCrcTxedData());
					buf.writeInt((int) this.getOffsetCurrent());
					return ByteBufUtil.getBytes(buf);
				} catch (Exception e) {
					throw new RuntimeException("data is invalid");
				} finally {
					ByteBufUtils.release(buf);
				}
			}
		}

		@Setter
		@Getter
		public static class OtaCmdFrameData implements Serializable {

			private static final long serialVersionUID = -8021490359836451143L;
			private int cmd;
			private int frameId;
			private int length;
			private byte[] payload;

			public OtaCmdFrameData() {
			}

			public OtaCmdFrameData(int cmd, int frameId, byte[] payload) {
				this.cmd = cmd;
				this.frameId = frameId;
				this.payload = payload;
			}

			/**
			 * 十六进制字符串
			 * 
			 * @return 十六进制字符串
			 */
			public String toHex() {
				ByteBuf buf = null;
				try {
					buf = ByteBufUtils.getDefaultByteBuf();
					buf.writeByte(this.getCmd());
					buf.writeByte(this.getFrameId());
					if (this.getFrameId() == 1) {
						buf.writeByte(this.getLength());
					}
					if (this.getPayload() != null) {
						buf.writeBytes(this.getPayload());
					}
					return ByteBufUtil.hexDump(buf);
				} catch (Exception e) {
					throw new RuntimeException("data is invalid");
				} finally {
					ByteBufUtils.release(buf);
				}
			}

			public byte[] toByteArray() {
				return HexUtils.toByteArray(this.toHex());
			}

			public static OtaCmdFrameData parseFromHex(String hex) {
				return parseFromByteArray(HexUtils.toByteArray(hex));
			}

			public static OtaCmdFrameData parseFromByteArray(byte[] bytes) {
				OtaCmdFrameData data = new OtaCmdFrameData();
				ByteBuf buf = null;
				try {
					buf = ByteBufUtils.getDefaultByteBuf();
					buf.writeBytes(bytes);
					data.setCmd(buf.readUnsignedByte());
					data.setFrameId(buf.readUnsignedByte());
					if (data.getFrameId() == 1 && buf.readableBytes() > 0) {
						data.setLength(buf.readUnsignedByte());
					}
					if (buf.readableBytes() > 0) {
						byte[] payload = new byte[buf.readableBytes()];
						buf.readBytes(payload);
						data.setPayload(payload);
						data.setLength(payload.length);
					}
					return data;
				} catch (Exception e) {
					throw new RuntimeException("data is invalid");
				} finally {
					ByteBufUtils.release(buf);
				}
			}
		}

		public OtaCmdData() {
		}

		public OtaCmdData(int cmd, byte[] payload) {
			this.cmd = cmd;
			this.payload = payload;
		}

		/**
		 * 转换为多帧数据包
		 * 
		 * @param mtu mtu
		 * @return 多帧数据包
		 */
		public List<OtaCmdFrameData> toOtaCmdFrameData(int mtu) {
			List<OtaCmdFrameData> result = new ArrayList<>();
			byte[] byteArray = this.getPayload();
			int frameId = 1;
			// 不用分帧
			if (byteArray == null || byteArray.length + 3 <= mtu - 3) {
				OtaCmdFrameData frameData = new OtaCmdFrameData();
				frameData.setCmd(this.getCmd());
				frameData.setFrameId(frameId);
				if (byteArray != null) {
					frameData.setPayload(byteArray);
					frameData.setLength(byteArray.length);
				} else {
					frameData.setLength(0);
				}
				result.add(frameData);
				return result;
			}
			// 起始帧
			OtaCmdFrameData frameData = new OtaCmdFrameData();
			frameData.setCmd(this.getCmd());
			frameData.setPayload(Arrays.copyOfRange(byteArray, 0, mtu - 3 - 3));
			frameData.setFrameId(frameId++);
			frameData.setLength(byteArray.length);
			result.add(frameData);

			byte[] toSplit = Arrays.copyOfRange(byteArray, mtu - 3 - 3, byteArray.length);
			byte[][] splitArr = ArrayUtil.split(toSplit, mtu - 3 - 2);
			for (int i = 0; i < splitArr.length; i++) {
				byte[] payload = splitArr[i];
				frameData = new OtaCmdFrameData();
				frameData.setCmd(this.getCmd());
				frameData.setPayload(payload);
				frameData.setFrameId(frameId++);
				result.add(frameData);
			}
			return result;
		}

	}

	/**
	 * 文件块
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class FileChunkData implements Serializable {
		private static final long serialVersionUID = 3011056133339129724L;
		private int taskId;
		private int index;
		private byte[] content;
	}

	/**
	 * 应用层数据
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class CmdData implements Serializable {

		private static final long serialVersionUID = -8021490359836451143L;
		private int category;
		private int cmd;
		private byte[] payload;

		public CmdData() {
		}

		public CmdData(int category, int cmd) {
			this(category, cmd, null);
		}

		public CmdData(int category, int cmd, byte[] payload) {
			this.category = category;
			this.cmd = cmd;
			this.payload = payload;
		}

		/**
		 * 十六进制字符串
		 * 
		 * @return 十六进制字符串
		 */
		public String toHex() {
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeByte(this.getCategory());
				buf.writeByte(this.getCmd());
				if (this.getPayload() != null) {
					buf.writeBytes(this.getPayload());
				}
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		public byte[] toByteArray() {
			return HexUtils.toByteArray(this.toHex());
		}

		public static CmdData parseFromHex(String hex) {
			return parseFromByteArray(HexUtils.toByteArray(hex));
		}

		public static CmdData parseFromByteArray(byte[] bytes) {
			CmdData data = new CmdData();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(bytes);
				data.setCategory(buf.readUnsignedByte());
				data.setCmd(buf.readUnsignedByte());
				if (buf.readableBytes() > 0) {
					byte[] payload = new byte[buf.readableBytes()];
					buf.readBytes(payload);
					data.setPayload(payload);
				}
				return data;
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}
	}

	/**
	 * 传输层数据
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class TransportLayerData implements Serializable {

		private static final long serialVersionUID = -2800006825337570260L;
		private int ctrl;
		private int port;
		private int seq;
		private int length;
		private Integer debug;
		private byte[] payload;
		private long crc32;
		private TransportLayerCtrlData ctrlData;

		public static TransportLayerData newInstance(int seq, boolean request, byte[] payload) {
			TransportLayerCtrlData ctrlData = new TransportLayerCtrlData();
			ctrlData.setDebug(false);
			ctrlData.setEncryption(false);
			ctrlData.setRequest(request);
			ctrlData.setResponse(!request);
			int ctrl = ctrlData.value();
			TransportLayerData transportLayerData = new TransportLayerData();
			transportLayerData.setCtrl(ctrl);
			transportLayerData.setPort(1);
			transportLayerData.setSeq(seq);
			if (ctrlData.isDebug()) {
				transportLayerData.setDebug(0xaaaa);
			}
			if (payload != null) {
				transportLayerData.setPayload(payload);
				transportLayerData.setLength(transportLayerData.getPayload().length);
			}
			return transportLayerData;
		}

		public static TransportLayerData response(int seq, byte[] payload) {
			return newInstance(seq, false, payload);
		}

		public static TransportLayerData request(int seq, byte[] payload) {
			return newInstance(seq, true, payload);
		}

		/**
		 * 十六进制字符串
		 * 
		 * @return 十六进制字符串
		 */
		public String toHex() {
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeByte(this.getCtrl());
				buf.writeByte(this.getPort());
				buf.writeShortLE(this.getSeq());
				buf.writeShortLE(this.getLength());
				if (this.getDebug() != null) {
					buf.writeShortLE(this.getDebug());
				}
				if (this.getPayload() != null) {
					buf.writeBytes(this.getPayload());
				}
				this.crc32 = CrcUtils.crc32(ByteBufUtil.getBytes(buf));
				buf.writeIntLE(Long.valueOf(this.getCrc32()).intValue());
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * 字节流
		 * 
		 * @return 字节流
		 */
		public byte[] toByteArray() {
			return HexUtils.toByteArray(this.toHex());
		}

		public static TransportLayerData parseFromHex(String hex) {
			TransportLayerData data = new TransportLayerData();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(HexUtils.toByteArray(hex));
				data.setCtrl(buf.readUnsignedByte());
				data.setPort(buf.readUnsignedByte());
				data.setSeq(buf.readUnsignedShortLE());
				data.setLength(buf.readUnsignedShortLE());
				TransportLayerCtrlData ctrlData = TransportLayerCtrlData.parseFromInt(data.getCtrl());
				data.setCtrlData(ctrlData);
				if (ctrlData.isDebug()) {
					data.setDebug(buf.readUnsignedShortLE());
				}
				if (buf.readableBytes() > 4) {
					byte[] payload = new byte[buf.readableBytes() - 4];
					buf.readBytes(payload);
					data.setPayload(payload);
				}
				data.setCrc32(buf.readUnsignedIntLE());
				return data;
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		public static TransportLayerData parseFromLinkLayerData(List<LinkLayerData> linkLayerDataList) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			for (LinkLayerData linkLayerData : linkLayerDataList) {
				if (linkLayerData.getPayload() != null) {
					try {
						out.write(linkLayerData.getPayload());
						out.flush();
					} catch (IOException e) {
						throw new RuntimeException(e);
					}
				}
			}
			return TransportLayerData.parseFromHex(HexUtils.toHex(out.toByteArray()));
		}

		/**
		 * 转换为链路层数据包
		 * 
		 * @param mtu mtu
		 * @return 链路层数据包
		 */
		public List<LinkLayerData> toLinkLayerData(int mtu) {
			List<LinkLayerData> result = new ArrayList<>();
			byte[] byteArray = this.toByteArray();
			// 不用分帧
			if (byteArray.length + 6 <= mtu - 3) {
				LinkLayerData.LinkLayerCtrlData ctrlData = new LinkLayerData.LinkLayerCtrlData();
				ctrlData.setFirst(true);
				ctrlData.setFinish(true);
				ctrlData.setHasHigherLength(true);
				LinkLayerData linkLayerData = new LinkLayerData();
				linkLayerData.setPayload(byteArray);
				linkLayerData.setHigherLength(byteArray.length);
				linkLayerData.setSeq(0);
				linkLayerData.setLength(linkLayerData.getPayload().length);
				linkLayerData.setCtrl(ctrlData.value());
				linkLayerData.setCtrlData(ctrlData);
				result.add(linkLayerData);
				return result;
			}
			int seq = 0;
			// 起始帧
			LinkLayerData linkLayerData = new LinkLayerData();
			LinkLayerData.LinkLayerCtrlData ctrlData = new LinkLayerData.LinkLayerCtrlData();
			ctrlData.setFirst(true);
			ctrlData.setFinish(false);
			ctrlData.setHasHigherLength(true);
			linkLayerData.setCtrl(ctrlData.value());
			linkLayerData.setCtrlData(ctrlData);
			linkLayerData.setPayload(Arrays.copyOfRange(byteArray, 0, mtu - 3 - 6));
			linkLayerData.setHigherLength(byteArray.length);
			linkLayerData.setSeq(seq++);
			linkLayerData.setLength(linkLayerData.getPayload().length);
			result.add(linkLayerData);

			byte[] toSplit = Arrays.copyOfRange(byteArray, mtu - 3 - 6, byteArray.length);
			byte[][] splitArr = ArrayUtil.split(toSplit, mtu - 3 - 4);
			for (int i = 0; i < splitArr.length; i++) {
				byte[] payload = splitArr[i];
				linkLayerData = new LinkLayerData();
				ctrlData = new LinkLayerData.LinkLayerCtrlData();
				ctrlData.setFirst(false);
				ctrlData.setFinish(i == splitArr.length - 1);
				ctrlData.setHasHigherLength(false);
				linkLayerData.setCtrl(ctrlData.value());
				linkLayerData.setCtrlData(ctrlData);
				linkLayerData.setPayload(payload);
				linkLayerData.setSeq(seq++);
				linkLayerData.setLength(linkLayerData.getPayload().length);
				result.add(linkLayerData);
			}
			return result;
		}

		/**
		 * ctrl控制字段数据
		 * 
		 * @author grit
		 *
		 */
		@Setter
		@Getter
		public static class TransportLayerCtrlData implements Serializable {
			private static final long serialVersionUID = 3090088698397402626L;
			private boolean request;// bit0 请求响应标志
			private boolean response;// bit1 响应帧标志
			private boolean encryption;// bit2 加密标志，为1表示payload为加密数据
			private boolean debug;// bit3 存在调试字段
			// bit4~bit7预留

			/**
			 * get ctrl
			 * 
			 * @return ctrl
			 */
			public int value() {
				StringBuilder fBuilder = new StringBuilder();
				fBuilder.append("0000");// 预留
				fBuilder.append(this.isDebug() ? "1" : "0");
				fBuilder.append(this.isEncryption() ? "1" : "0");
				fBuilder.append(this.isResponse() ? "1" : "0");
				fBuilder.append(this.isRequest() ? "1" : "0");
				return Integer.parseInt(fBuilder.toString(), 2);
			}

			/**
			 * 解析成对象
			 * 
			 * @param ctrl ctrl
			 * @return ctrl对象
			 */
			public static TransportLayerCtrlData parseFromInt(int ctrl) {
				TransportLayerCtrlData data = new TransportLayerCtrlData();
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(ctrl), 8, "0");
				data.setRequest("1".equals(binaryString.substring(7)));
				data.setResponse("1".equals(binaryString.substring(6, 7)));
				data.setEncryption("1".equals(binaryString.substring(5, 6)));
				data.setDebug("1".equals(binaryString.substring(4, 5)));
				return data;
			}

		}

	}

	/**
	 * 链路层数据
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class LinkLayerData implements Serializable {

		private static final long serialVersionUID = 3186710149661630615L;
		private int ctrl;
		private int seq;
		private int length;
		private Integer higherLength;
		private byte[] payload;
		private LinkLayerCtrlData ctrlData;

		/**
		 * 十六进制字符串
		 * 
		 * @return 十六进制字符串
		 */
		public String toHex() {
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeByte(this.getCtrl());
				buf.writeByte(this.getSeq());
				buf.writeShortLE(this.getLength());
				if (this.getHigherLength() != null) {
					buf.writeShortLE(this.getHigherLength());
				}
				if (this.getPayload() != null) {
					buf.writeBytes(this.getPayload());
				}
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		public static LinkLayerData parseFromHex(String hex) {
			return parseFromByteArray(HexUtils.toByteArray(hex));
		}

		public static LinkLayerData parseFromByteArray(byte[] byteArray) {
			LinkLayerData data = new LinkLayerData();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(byteArray);
				data.setCtrl(buf.readUnsignedByte());
				data.setSeq(buf.readUnsignedByte());
				data.setLength(buf.readUnsignedShortLE());
				LinkLayerCtrlData ctrlData = LinkLayerCtrlData.parseFromInt(data.getCtrl());
				data.setCtrlData(ctrlData);
				if (ctrlData.isHasHigherLength()) {
					data.setHigherLength(buf.readUnsignedShortLE());
				}
				if (buf.readableBytes() > 0) {
					data.setPayload(ByteBufUtil.getBytes(buf));
				}
				return data;
			} catch (Exception e) {
				throw new RuntimeException("data is invalid");
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * ctrl控制字段数据
		 * 
		 * @author grit
		 *
		 */
		@Setter
		@Getter
		public static class LinkLayerCtrlData implements Serializable {
			private static final long serialVersionUID = 8202109715729951995L;
			private boolean first;// bit0 为1表示为起始帧
			private boolean finish;// bit1 为1表示为结束帧
			private boolean hasHigherLength;// bit2 为1表示具有higherLen字段，否则该字段不存在
			// bit3~bit7预留

			/**
			 * get ctrl
			 * 
			 * @return ctrl
			 */
			public int value() {
				StringBuilder fBuilder = new StringBuilder();
				fBuilder.append("00000");// 预留
				fBuilder.append(this.isHasHigherLength() ? "1" : "0");
				fBuilder.append(this.isFinish() ? "1" : "0");
				fBuilder.append(this.isFirst() ? "1" : "0");
				return Integer.parseInt(fBuilder.toString(), 2);
			}

			/**
			 * 解析成对象
			 * 
			 * @param ctrl ctrl
			 * @return ctrl对象
			 */
			public static LinkLayerCtrlData parseFromInt(int ctrl) {
				LinkLayerCtrlData data = new LinkLayerCtrlData();
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(ctrl), 8, "0");
				data.setFirst("1".equals(binaryString.substring(7)));
				data.setFinish("1".equals(binaryString.substring(6, 7)));
				data.setHasHigherLength("1".equals(binaryString.substring(5, 6)));
				return data;
			}
		}

	}

	/**
	 * 连接MTU指令
	 * 
	 * @param seq 序列号
	 * @param mtu MTU
	 * @return 连接MTU指令
	 */
	public static TransportLayerData buildMtuRequest(int seq, int mtu) {
		byte[] payload = ConnectNegotiationParm_t.newBuilder().setMaxTransimissionUnit(mtu).build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(0, 1, payload).toByteArray());
	}

	/**
	 * 读取设备时间指令
	 * 
	 * @param seq 序列号
	 * @return 读取设备时间指令
	 */
	public static TransportLayerData buildReadDeviceTimeRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(1, 1).toByteArray());
	}

	/**
	 * 设置设备时间指令
	 * 
	 * @param seq          序列号
	 * @param timestamp    GTM时间，单位秒
	 * @param timezone     时区，单位分钟
	 * @param timezoneCity 时区对应城市，默认发英文，如：beijing、shanghai、hongkong、newyork
	 * @param timeFormat   时间显示格式，收到无效值不更新设置 0：无效 1：12小时制 2：24小时制
	 * @param dateFormat   日期显示格式，收到无效值不更新设置 0：无效 1：yyyy-m-d：2020-1-1 2：yyyy/m/d
	 *                     3：d-m-yyyy 4：d/m/yyyy 5：yyyy年m月d日 6：m-d 7：m/d
	 *                     8：d-mmm-yyyy：1-Jan-20 9：d-mmm
	 * @return 设置设备时间指令
	 */
	public static TransportLayerData buildSetDeviceTimeRequest(int seq, int timestamp, int timezone,
			String timezoneCity, int timeFormat, int dateFormat) {
		byte[] payload = Time_t.newBuilder().setTimestamp(timestamp).setTimezone(timezone).setTimezoneCity(timezoneCity)
				.setTimeFormat(timeFormat).setDateFormat(dateFormat).build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(1, 2, payload).toByteArray());
	}

	/**
	 * 读取设备版本信息指令
	 * 
	 * @param seq 序列号
	 * @return 读取设备版本信息指令
	 */
	public static TransportLayerData buildReadDeviceInfoRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(1, 3).toByteArray());
	}

	/**
	 * 读取设备电量指令
	 * 
	 * @param seq 序列号
	 * @return 读取设备电量指令
	 */
	public static TransportLayerData buildReadDeviceBatteryRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(1, 4).toByteArray());
	}

	/**
	 * 获取心率相关设置指令
	 * 
	 * @param seq 序列号
	 * @return 获取心率相关设置指令
	 */
	public static TransportLayerData buildGetHrSwitchRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(2, 1).toByteArray());
	}

	/**
	 * 获取日常数据记录指令
	 * 
	 * @param seq        序列号
	 * @param dataType   数据类型
	 * @param recordType 记录类型
	 * @return 获取日常数据记录指令
	 */
	public static TransportLayerData buildGetRecordDataRequest(int seq, int dataType, int recordType) {
		byte[] payload = RecordData_t.newBuilder().setDataType(dataType).setRecordType(recordType).build()
				.toByteArray();
		return TransportLayerData.request(seq, new CmdData(2, 11, payload).toByteArray());
	}

	/**
	 * 获取睡眠报告指令
	 * 
	 * @param seq 序列号
	 * @return 获取睡眠报告指令
	 */
	public static TransportLayerData buildGetSleepReportRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(2, 12).toByteArray());
	}

	/**
	 * 读取压力值指令
	 * 
	 * @param seq    序列号
	 * @param status 所处状态 0x01：睡前
	 * @return 读取压力值指令
	 */
	public static TransportLayerData buildGetPressureStatusRequest(int seq, int status) {
		byte[] payload = PressureStatusReq_t.newBuilder().setStatus(status).build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(2, 18, payload).toByteArray());
	}

	/**
	 * 获取日常活动数值指令
	 * 
	 * @param seq 序列号
	 * @return 获取日常活动数值指令
	 */
	public static TransportLayerData buildTodayActiveTotalRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(3, 7).toByteArray());
	}

	/**
	 * 获取运动记录ID指令
	 * 
	 * @param seq       序列号
	 * @param startTime 开始时间
	 * @param endTime   结束时间
	 * @return 获取运动记录ID指令
	 */
	public static TransportLayerData buildGetSportIdRequest(int seq, int startTime, int endTime) {
		byte[] payload = SportDescription_t.newBuilder().setEndTime(endTime).setStartTime(startTime).build()
				.toByteArray();
		return TransportLayerData.request(seq, new CmdData(3, 8, payload).toByteArray());
	}

	/**
	 * 获取运动记录文件指令
	 * 
	 * @param seq     序列号
	 * @param sportId 运动记录ID
	 * @return 获取运动记录文件指令
	 */
	public static TransportLayerData buildGetSportDetailFileRequest(int seq, String sportId) {
		byte[] payload = SportDetail_t.newBuilder().setSportIds(sportId).build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(3, 9, payload).toByteArray());
	}

	/**
	 * 获取7天活动历史汇总指令
	 * 
	 * @param seq 序列号
	 * @return 获取7天活动历史汇总指令
	 */
	public static TransportLayerData buildGetHistory7DayDataRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(3, 10).toByteArray());
	}

	/**
	 * 获取文件列表指令
	 * 
	 * @param seq      序列号
	 * @param fileType 文件类型
	 * @return 获取文件列表指令
	 */
	public static TransportLayerData buildGetFileListRequest(int seq, int fileType) {
		byte[] payload = GetFileListReq_t.newBuilder().setFileType(fileType).build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(8, 1, payload).toByteArray());
	}

	/**
	 * 获取文件指令
	 * 
	 * @param seq      序列号
	 * @param fileName 文件名
	 * @param fileType 文件类型
	 * @return 获取文件指令
	 */
	public static TransportLayerData buildGetFileRequest(int seq, String fileName, int fileType) {
		byte[] payload = GetFileRequest_t.newBuilder().setFilename(fileName).setFileType(fileType).build()
				.toByteArray();
		return TransportLayerData.request(seq, new CmdData(8, 2, payload).toByteArray());
	}

	/**
	 * 设备上报事件响应指令
	 * 
	 * @param seq 序列号
	 * @return 设备上报事件响应指令
	 */
	public static TransportLayerData buildEventResponse(int seq) {
		return TransportLayerData.response(seq, new CmdData(1, 16 + 0x80).toByteArray());
	}

	/**
	 * 发送文件响应指令
	 * 
	 * @param taskId       任务ID
	 * @param receivedSize 已接收的文件大小
	 * @param seq          序列号
	 * @param errorCode    错误码
	 * @return 发送文件响应指令
	 */
	public static TransportLayerData buildFileSendResponse(int taskId, int receivedSize, int seq, int errorCode) {
		byte[] payload = FileSendResponse.newBuilder().setTaskId(taskId).setErrorCode(errorCode)
				.setRecievedSize(receivedSize).build().toByteArray();
		return TransportLayerData.response(seq, new CmdData(8, 3 + 0x80, payload).toByteArray());
	}

	/**
	 * 发送文件块响应指令
	 * 
	 * @param taskId    任务ID
	 * @param seq       序列号
	 * @param errorCode 错误码
	 * @return 发送文件块响应指令
	 */
	public static TransportLayerData buildFileChunkSendResponse(int taskId, int seq, int errorCode) {
		byte[] payload = FileChunkSendResponse.newBuilder().setTaskId(taskId).setErrorCode(errorCode).build()
				.toByteArray();
		return TransportLayerData.response(seq, new CmdData(8, 4 + 0x80, payload).toByteArray());
	}

	/**
	 * 发送文件结束响应指令
	 * 
	 * @param taskId    任务ID
	 * @param seq       序列号
	 * @param errorCode 错误码
	 * @return 发送文件结束响应指令
	 */
	public static TransportLayerData buildFileSendCompleteResponse(int taskId, int seq, int errorCode) {
		byte[] payload = FileSendComplete_t.newBuilder().setTaskId(taskId).setErrorCode(errorCode).build()
				.toByteArray();
		return TransportLayerData.response(seq, new CmdData(8, 5 + 0x80, payload).toByteArray());
	}

	/**
	 * 获取绑定状态指令
	 * 
	 * @param seq 序列号
	 * @return 获取绑定状态指令
	 */
	public static TransportLayerData buildGetBindingStatusRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(0, 3).toByteArray());
	}

	/**
	 * 绑定设备指令
	 * 
	 * @param seq       序列号
	 * @param account   绑定账号或使用账号生成的唯一编码串，设备用与储存和对比
	 * @param masterMac 6个字节手机mac地址，可为空
	 * @return 绑定设备指令
	 */
	public static TransportLayerData buildBindRequest(int seq, String account, String masterMac) {
		Builder builder = BindReq_t.newBuilder().setAccount(account);
		if (!StringUtils.isEmpty(masterMac)) {
			try {
				builder.setMasterMac(ByteString.copyFrom(masterMac, "UTF-8"));
			} catch (UnsupportedEncodingException e) {
				throw new RuntimeException(e);
			}
		}
		byte[] payload = builder.build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(0, 4, payload).toByteArray());
	}

	/**
	 * 绑定响应指令
	 * 
	 * @param seq 序列号
	 * @return 绑定响应指令
	 */
	public static TransportLayerData buildBindConfirmResponse(int seq) {
		return TransportLayerData.request(seq, new CmdData(0, 5 + 0x80).toByteArray());
	}

	/**
	 * 下发绑定结果指令
	 * 
	 * @param seq        序列号
	 * @param bindResult 绑定结果，true成功，false失败
	 * @param errorMsg   手机自定义错误消息，可选字段
	 * @return 下发绑定结果指令
	 */
	public static TransportLayerData buildBindResultRequest(int seq, boolean bindResult, String errorMsg) {
		cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.BindResult_t.Builder builder = BindResult_t
				.newBuilder().setBindResult(bindResult);
		if (!StringUtils.isEmpty(errorMsg)) {
			builder.setErrorMsg(errorMsg);
		}
		byte[] payload = builder.build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(0, 6, payload).toByteArray());
	}

	/**
	 * 解除绑定设备指令
	 * 
	 * @param seq     序列号
	 * @param account 绑定账号或使用账号生成的唯一编码串，设备用与储存和对比
	 * @return 解除绑定设备指令
	 */
	public static TransportLayerData buildUnBindRequest(int seq, String account) {
		cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.UnbindReq_t.Builder builder = UnbindReq_t.newBuilder()
				.setAccount(account);
		byte[] payload = builder.build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(0, 7, payload).toByteArray());
	}

	/**
	 * 获取用户信息指令
	 * 
	 * @param seq 序列号
	 * @return 获取用户信息指令
	 */
	public static TransportLayerData buildGetUserInfoRequest(int seq) {
		return TransportLayerData.request(seq, new CmdData(2, 7).toByteArray());
	}

	/**
	 * 设置用户信息指令
	 * 
	 * @param seq      序列号
	 * @param nickname 昵称
	 * @param sex      性别，1：男，0：女
	 * @param birthday 生日
	 * @param height   身高，单位：厘米
	 * @param weight   体重，单位：KG
	 * 
	 * @return 设置用户信息指令
	 */
	public static TransportLayerData buildSetUserInfoRequest(int seq, String nickname, Integer sex, Date birthday,
			Integer height, Integer weight) {
		cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.UserInfo_t.Builder builder = UserInfo_t.newBuilder();
		if (!StringUtils.isEmpty(nickname)) {
			builder.setNickName(nickname);
		}
		if (sex != null) {
			builder.setGender(sex);
		}
		if (birthday != null) {
			builder.setAge(DateUtil.ageOfNow(birthday));
			Calendar calendar = CalendarUtil.calendar(birthday);
			int year = calendar.get(Calendar.YEAR);
			int month = calendar.get(Calendar.MONTH) + 1;
			int day = calendar.get(Calendar.DAY_OF_MONTH);
			StringBuilder birthdayBuilder = new StringBuilder();
			birthdayBuilder.append(StringUtils.leftPad(Integer.toHexString(year), 4, "0"));
			birthdayBuilder.append(StringUtils.leftPad(Integer.toHexString(month), 2, "0"));
			birthdayBuilder.append(StringUtils.leftPad(Integer.toHexString(day), 2, "0"));
			builder.setBirthday(Integer.parseInt(birthdayBuilder.toString(), 16));
		}
		if (height != null) {
			builder.setHeight(height);
		}
		if (weight != null) {
			builder.setWeight(weight);
		}
		byte[] payload = builder.build().toByteArray();
		return TransportLayerData.request(seq, new CmdData(2, 8, payload).toByteArray());
	}

	/**
	 * 时区，单位：分钟
	 * 
	 * @return 时区
	 */
	public static int timezone() {
		Calendar calendar = Calendar.getInstance();
		return (calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)) / (60 * 1000);
	}

	/**
	 * 读取数据头 0xa5a5
	 * 
	 * @param buffer 缓存
	 * @param sb     字符缓存
	 */
	public static void readDataHeader(ByteBuf buffer, StringBuilder sb) {
		short h1 = buffer.readUnsignedByte();
		while (h1 != 0xa5) {
			sb.append(StringUtils.leftPad(Integer.toHexString(h1), 2, "0"));
			h1 = buffer.readUnsignedByte();
			if (buffer.readableBytes() == 0) {
				break;
			}
		}
		if (buffer.readableBytes() == 0) {
			return;
		}
		short h2 = buffer.readUnsignedByte();
		if (h2 != 0xa5) {
			sb.append(StringUtils.leftPad(Integer.toHexString(h1), 2, "0"));
			sb.append(StringUtils.leftPad(Integer.toHexString(h2), 2, "0"));
			if (buffer.readableBytes() == 0) {
				return;
			}
			readDataHeader(buffer, sb);
		}
	}

	public static PBPacket readPBDataPacket(ByteBuf buffer) {
		StringBuilder sb = new StringBuilder();
		MioBandCmd.readDataHeader(buffer, sb);
		if (sb.length() > 0) {
			log.warn("\n***************************\n跳过无效数据：" + sb.toString() + "\n***************************");
		}
		if (buffer.readableBytes() == 0) {
			return null;
		}
		PBPacket pbPacket = new PBPacket();
		long pbStartTime = buffer.readUnsignedIntLE();
		pbPacket.setStartTime(pbStartTime);
		long pbEndTime = buffer.readUnsignedIntLE();
		pbPacket.setEndTime(pbEndTime);
		byte packageType = buffer.readByte();
		pbPacket.setPackageType(packageType);
		// 预留1字节
		byte pre1 = buffer.readByte();
		pbPacket.setPre(pre1);
		int checkSum = buffer.readUnsignedShortLE();
		pbPacket.setCheckSum(checkSum);
		int dataLength = buffer.readUnsignedShortLE();
		pbPacket.setDataLength(dataLength);
		if (dataLength > buffer.readableBytes()) {
			buffer.clear();
			throw new RuntimeException("数据包长度异常");
		}
		// PB数据包
		byte[] dataPacket = new byte[dataLength];
		buffer.readBytes(dataPacket);
		pbPacket.setPbData(dataPacket);
		return pbPacket;
	}

	@Setter
	@Getter
	public static class PBPacket {
		private long startTime;
		private long endTime;
		private int packageType;
		private int pre;
		private int checkSum;
		private int dataLength;
		private byte[] pbData;
	}

	@Setter
	@Getter
	public static class FileHeader {
		private String fileType;
		private int bitmap;
		private int version;
		private byte[] pre;
	}

	public static FileHeader readFileHeader(byte[] header) {
		FileHeader fileHeader = new FileHeader();
		ByteBuf buffer = null;
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(header, 0, 32));
			byte[] fileTypeBytes = new byte[8];
			buffer.readBytes(fileTypeBytes);
			int bitmap = buffer.readUnsignedShortLE();
			int version = buffer.readUnsignedShortLE();
			// 预留20字节
			byte[] pre = new byte[20];
			buffer.readBytes(pre);
			fileHeader.setFileType(HexUtils.decodeHexStr(ByteBufUtil.hexDump(fileTypeBytes)));
			fileHeader.setBitmap(bitmap);
			fileHeader.setVersion(version);
			fileHeader.setPre(pre);
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return fileHeader;
	}

	public static List<History7DayData_t> parseHistory7DayFile(byte[] fileContent) {
		log.debug("【7天活动历史汇总】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<History7DayData_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				History7DayData_t pbData = null;
				try {
					pbData = MioBandPB.History7DayData_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					throw new RuntimeException(e);
				}
				log.debug("【7天活动历史汇总】时间：" + formatUtc(pbData.getDayUtc()) + ",卡路里：" + pbData.getDayCalorie() + ",步数："
						+ pbData.getDayStep());
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static List<SleepReport_t> parseSleepReportFile(byte[] fileContent) {
		log.debug("【睡眠报告】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<SleepReport_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				SleepReport_t pbData = null;
				try {
					pbData = MioBandPB.SleepReport_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					throw new RuntimeException(e);
				}
				log.debug("【睡眠报告】入睡时间：" + formatUtc(pbData.getFallSleep()) + ",醒来时间：" + formatUtc(pbData.getSleepOut())
						+ ",深睡持续时间：" + pbData.getDeepSleep() + ",浅睡持续时间：" + pbData.getLightSleep());
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static List<Spo2DataPacket_t> parseSpo2DataFile(byte[] fileContent) {
		log.debug("【血氧】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<Spo2DataPacket_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				Spo2DataPacket_t pbData = null;
				try {
					pbData = MioBandPB.Spo2DataPacket_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					throw new RuntimeException(e);
				}
				log.debug("【血氧】开始时间：" + formatUtc(pbData.getStartTime()));
				log.debug("时间间隔：" + pbData.getTimeInterval());
				if (pbData.getSpo2Data() != null) {
					log.debug("血氧值：" + JsonUtils
							.toJson(ProtobufUtils.toUnsignedIntegerList(pbData.getSpo2Data().getSpo2Value1())));
				}
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static List<HrDataPacket_t> parseHrDataPacketFile(byte[] fileContent) {
		log.debug("【心率文件】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<HrDataPacket_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				HrDataPacket_t pbData = null;
				try {
					pbData = MioBandPB.HrDataPacket_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					throw new RuntimeException(e);
				}
				log.debug("【心率】开始时间：" + formatUtc(pbData.getStartTime()));
				log.debug("时间间隔：" + pbData.getTimeInterval());
				log.debug("可信度：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(pbData.getHrData().getReliability())));
				log.debug("类型：" + JsonUtils.toJson(ProtobufUtils.toIntegerList(pbData.getHrData().getType())));
				List<Integer> hrList = ProtobufUtils.toUnsignedIntegerList(pbData.getHrData().getHrValue());
				log.debug("心率值：" + JsonUtils.toJson(hrList));
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static List<DayActiveData_t> parseDayActiveDataPacketFile(byte[] fileContent) {
		log.debug("【日常活动】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<DayActiveData_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				DayActiveData_t pbData = null;
				try {
					pbData = MioBandPB.DayActiveData_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					throw new RuntimeException(e);
				}
				log.debug("【日常活动】时间：" + formatUtc(pbData.getDayUtc()) + ",卡路里：" + pbData.getDayCalorie() + ",步数："
						+ pbData.getDayStep());
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static List<ActiveDataPacket_t> parseActiveDataPacketFile(byte[] fileContent) {
		log.debug("【日常活动状态】" + ByteBufUtil.hexDump(fileContent));
		FileHeader fileHeader = MioBandCmd.readFileHeader(fileContent);
		log.debug("文件头：" + JsonUtils.toJson(fileHeader));
		ByteBuf buffer = null;
		List<ActiveDataPacket_t> result = new ArrayList<>();
		try {
			buffer = ByteBufUtils.getDefaultByteBuf();
			buffer.writeBytes(Arrays.copyOfRange(fileContent, 32, fileContent.length));
			int index = 1;
			while (buffer.readableBytes() > 0) {
				log.debug("\n第" + (index++) + "个数据包");
				PBPacket pbDataPacket = MioBandCmd.readPBDataPacket(buffer);
				if (pbDataPacket == null || pbDataPacket.getPbData() == null) {
					return result;
				}
				log.debug("PB数据包：" + ByteBufUtil.hexDump(pbDataPacket.getPbData()));
				ActiveDataPacket_t pbData = null;
				try {
					pbData = MioBandPB.ActiveDataPacket_t.parseFrom(pbDataPacket.getPbData());
				} catch (InvalidProtocolBufferException e) {
					log.warn(e.getMessage());
					continue;
				}
				log.debug("【日常活动状态】时间间隔：" + pbData.getInterval());
				if (!CollectionUtils.isEmpty(pbData.getActiveDataList())) {
					pbData.getActiveDataList().stream().forEach(activeData -> {
						log.debug("时间：" + formatUtc(activeData.getUtc()) + ",卡路里：" + activeData.getCalorie() + ",步数："
								+ activeData.getStep());
					});
				}
				result.add(pbData);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buffer);
		}
		return result;
	}

	public static String formatUtc(int utc) {
		return DateFormatUtils.format(new Date(Long.valueOf(utc) * 1000), "yyyy-MM-dd HH:mm:ss");
	}

}
