package cn.suredoc.sdk.device.protocol.cmd;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import cn.hutool.core.util.ArrayUtil;
import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * HW805心率带指令
 * 
 * @author grit
 *
 */
@Slf4j
public class HW805BandCmd {
	/**
	 * 主服务UUID
	 */
	public static final String MAIN_SERVICE_UUID = "0000fd00-0000-1000-8000-00805f9b34fb";
	/**
	 * 心率服务UUID
	 */
	public static final String HEART_RATE_SERVICE_UUID = "0000180d-0000-1000-8000-00805f9b34fb";
	/**
	 * 写入数据主通道：write without response
	 */
	public static final String MAIN_WRITE_CHARACTERISTIC_UUID = "0000fd1a-0000-1000-8000-00805f9b34fb";
	/**
	 * 手环数据通知通道：notify
	 */
	public static final String MAIN_NOTIFY_CHARACTERISTIC_UUID = "0000fd19-0000-1000-8000-00805f9b34fb";
	/**
	 * 手环数据通知通道：notify
	 */
	public static final String MAIN_NOTIFY_CHARACTERISTIC_UUID_SHORT = "fd19";
	/**
	 * 简单协议写入数据通道：write without response
	 */
	public static final String SIMPLE_WRITE_CHARACTERISTIC_UUID = "0000fd0a-0000-1000-8000-00805f9b34fb";
	/**
	 * 简单协议手环数据通知通道：notify
	 */
	public static final String SIMPLE_NOTIFY_CHARACTERISTIC_UUID = "0000fd09-0000-1000-8000-00805f9b34fb";
	/**
	 * 简单协议手环数据通知通道：notify
	 */
	public static final String SIMPLE_NOTIFY_CHARACTERISTIC_UUID_SHORT = "fd09";
	/**
	 * 心率数据通知通道：notify
	 */
	public static final String HEART_RATE_NOTIFY_CHARACTERISTIC_UUID = "00002a37-0000-1000-8000-00805f9b34fb";
	/**
	 * 心率数据通知通道：notify
	 */
	public static final String HEART_RATE_NOTIFY_CHARACTERISTIC_UUID_SHORT = "2a37";

	/**
	 * 应用层数据
	 * 
	 * @author grit
	 *
	 */
	@Setter
	@Getter
	public static class AppLayerData implements Serializable {

		private static final long serialVersionUID = -2800006825337570260L;
		private int seq;
		private int cmd;
		private int version;
		private boolean customized;
		private int headerReserved;
		private List<AppLayerKeyValueData> payload;

		public static enum AckType {
			/**
			 * 二进制：00，0
			 */
			NO_ACK,
			/**
			 * 二进制：01，1
			 */
			CONFIRM_ACK,
			/**
			 * 二进制：10，2
			 */
			DATA_ACK,
			/**
			 * 二进制：11，3
			 */
			RESERVED;

			public static AckType fromInt(int ackType) {
				switch (ackType) {
				case 0:
					return NO_ACK;
				case 1:
					return CONFIRM_ACK;
				case 2:
					return DATA_ACK;
				default:
					return RESERVED;
				}
			}

			public int value() {
				switch (this) {
				case NO_ACK:
					return 0;
				case CONFIRM_ACK:
					return 1;
				case DATA_ACK:
					return 2;
				default:
					return 3;
				}
			}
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
				buf.writeShort(this.getSeq());
				buf.writeByte(this.getCmd());

				StringBuilder fBuilder = new StringBuilder();
				fBuilder.append(StringUtils.leftPad(Integer.toBinaryString(this.getVersion()), 4, "0"));
				fBuilder.append(this.isCustomized() ? "1" : "0");
				fBuilder.append("000");// 预留
				buf.writeByte(Integer.parseInt(fBuilder.toString(), 2));
				if (this.getPayload() != null) {
					for (AppLayerKeyValueData keyValueData : this.getPayload()) {
						buf.writeByte(keyValueData.getKey());
						buf.writeByte(keyValueData.getAckType().value());
						buf.writeByte(keyValueData.getKeyLength());
						if (keyValueData.getKeyValue() != null) {
							buf.writeBytes(keyValueData.getKeyValue());
						}
					}
				}
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				e.printStackTrace();
				throw new RuntimeException(e.getMessage());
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

		/**
		 * 解析应用层数据
		 * 
		 * @param hex 十六进制字符串
		 * @return 解析结果
		 */
		public static AppLayerData parseFromHex(String hex) {
			AppLayerData data = new AppLayerData();
			ByteBuf buf = null;
			ByteBuf keyValueBuf = ByteBufUtils.getDefaultByteBuf();
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(HexUtils.toByteArray(hex));
				data.setSeq(buf.readUnsignedShort());
				if (buf.readableBytes() == 0) {
					return data;
				}
				data.setCmd(buf.readUnsignedByte());
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(buf.readByte()), 8, "0");
				data.setVersion(Integer.valueOf(binaryString.substring(0, 4), 2));
				data.setCustomized(binaryString.substring(4, 5).equals("1"));

				List<AppLayerKeyValueData> payload = new ArrayList<HW805BandCmd.AppLayerData.AppLayerKeyValueData>();
				data.setPayload(payload);
				while (buf.readableBytes() >= 3) {
					AppLayerKeyValueData keyValueData = new AppLayerKeyValueData();
					keyValueData.setKey(buf.readUnsignedByte());
					String ackBinaryString = StringUtils.leftPad(Integer.toBinaryString(buf.readByte()), 8, "0");
					keyValueData.setAckType(AckType.fromInt(Integer.valueOf(ackBinaryString.substring(6), 2)));
					keyValueData.setKeyLength(buf.readUnsignedByte());
					if (keyValueData.getKeyLength() > 0) {
						byte[] keyValue = new byte[keyValueData.getKeyLength()];
						buf.readBytes(keyValue);
						keyValueData.setKeyValue(keyValue);
						keyValueBuf.writeBytes(keyValueData.getKeyValue());
					}
					// TODO
					switch (data.getCmd()) {
					// 实时数据
					case 0x01: {
						switch (keyValueData.getKey()) {
						// 步频
						case 0x02: {
							if (keyValueBuf.readableBytes() >= 4) {
								// 当前总步数
								int totalSteps = keyValueBuf.readUnsignedMedium();
								// 步频
								int cadence = keyValueBuf.readUnsignedByte();
								log.info("当前总步数：" + totalSteps + "，步频：" + cadence);
							}
							break;
						}
						// 温度
						case 0x04: {
							if (keyValueBuf.readableBytes() >= 2) {
								// 当前温度
								int temp = keyValueBuf.readShort();
								log.info("当前温度：" + temp / 100.00 + ",原始值：" + temp);
							}
							break;
						}
						}
						break;
					}
					// 历史数据
					case 0x04: {
						switch (keyValueData.getKey()) {
						// 心率数据
						case 0x08: {
							List<HRKeyValue> hrData = new ArrayList<HW805BandCmd.AppLayerData.HRKeyValue>();
							keyValueData.setHrData(hrData);
							while (keyValueBuf != null && keyValueBuf.readableBytes() > 5) {
								int segmentDataLen = keyValueBuf.readUnsignedByte();
								long utc = keyValueBuf.readUnsignedInt();
								for (int x = 0; x < segmentDataLen; x++) {
									HRKeyValue hrKeyValue = new HRKeyValue();
									int hr = keyValueBuf.readUnsignedByte();
									hrKeyValue.setHr(hr);
									hrKeyValue.setTimestamp(utc);
									// 每2秒存储一个心率
									utc += 2;
									hrData.add(hrKeyValue);
								}
							}
							break;
						}
						// 计步数据
						case 0x09: {
							List<StepsKeyValue> stepsData = new ArrayList<HW805BandCmd.AppLayerData.StepsKeyValue>();
							keyValueData.setStepsData(stepsData);
							while (keyValueBuf != null && keyValueBuf.readableBytes() >= 8) {
								int segmentDataLen = keyValueBuf.readUnsignedByte();
								long utc = keyValueBuf.readUnsignedInt();
								int time = keyValueBuf.readUnsignedByte();// 步数数据中最后一组数据运动时间，单位为分钟
								log.info("utc：" + utc + ",segmentDataLen:" + segmentDataLen + ",time:" + time);

								for (int x = 0; x < segmentDataLen / 2; x++) {
									StepsKeyValue stepsKeyValue = new StepsKeyValue();
									int steps = keyValueBuf.readUnsignedShort();
									stepsKeyValue.setSteps(steps);
									stepsKeyValue.setStartTimestamp(utc);
									if (x == (segmentDataLen / 2) - 1) {
										utc += time * 60;
									} else {
										// 每十五分钟存储一笔步数
										utc += 15 * 60;
									}
									stepsKeyValue.setEndTimestamp(utc);
									stepsData.add(stepsKeyValue);
								}
							}
							break;
						}
						// 皮肤温度数据
						case 0x0C: {
							List<SkinTemperatureKeyValue> skinTemperatureData = new ArrayList<HW805BandCmd.AppLayerData.SkinTemperatureKeyValue>();
							keyValueData.setSkinTemperatureData(skinTemperatureData);
							while (keyValueBuf != null && keyValueBuf.readableBytes() > 6) {
								int segmentDataLen = keyValueBuf.readUnsignedByte();
								long utc = keyValueBuf.readUnsignedInt();
								int time = keyValueBuf.readUnsignedByte();// 步数数据中最后一组数据运动时间，单位为分钟
								for (int x = 0; x < segmentDataLen; x++) {
									SkinTemperatureKeyValue skinTemperatureKeyValue = new SkinTemperatureKeyValue();
									int skinTemperature = keyValueBuf.readUnsignedByte();
									skinTemperatureKeyValue.setTemperature(skinTemperature);
									skinTemperatureKeyValue.setTimestamp(utc);
									if (x == segmentDataLen - 1) {
										utc += time * 60;
									} else {
										// 每十五分钟存储一笔皮肤温度
										utc += 15 * 60;
									}
									skinTemperatureData.add(skinTemperatureKeyValue);
								}
							}
							break;
						}
						// 历史数据传输完毕
						case 0xFF: {
							break;
						}
						}
						break;
					}
					// 协议版本
					case 0x05: {
						break;
					}
					}
					payload.add(keyValueData);
				}
				return data;
			} catch (Exception e) {
				e.printStackTrace();
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
				ByteBufUtils.release(keyValueBuf);
			}
		}

		/**
		 * 从传输层解析为应用层数据包
		 * 
		 * @param transportLayerDataList 传输层数据
		 * @return 应用层数据
		 */
		public static AppLayerData parseFrom(List<TransportLayerData> transportLayerDataList) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			for (TransportLayerData transportLayerData : transportLayerDataList) {
				if (transportLayerData.getPayload() != null) {
					try {
						out.write(transportLayerData.getPayload());
						out.flush();
					} catch (IOException e) {
						throw new RuntimeException(e);
					}
				}
			}
			return AppLayerData.parseFromHex(HexUtils.toHex(out.toByteArray()));
		}

		/**
		 * 转换为传输层数据包
		 * 
		 * @return 传输层数据包
		 */
		public List<TransportLayerData> toTransportLayerData() {
			int mtu = 23;// 固定20字节一包
			List<TransportLayerData> result = new ArrayList<>();
			byte[] byteArray = this.toByteArray();
			// 不用分帧
			if (byteArray.length + 4 <= mtu - 3) {
				TransportLayerData.TransportLayerIdentifierData identifierData = new TransportLayerData.TransportLayerIdentifierData();
				identifierData.setSingle(true);
				identifierData.setFinish(false);
				identifierData.setHasAck(false);// TODO
				identifierData.setSeq(0);
				TransportLayerData transportLayerData = new TransportLayerData();
				transportLayerData.setPayload(byteArray);
				transportLayerData.setLength(transportLayerData.getPayload().length + 4);
				transportLayerData.setIdentifier(identifierData.value());
				transportLayerData.setIdentifierData(identifierData);
				result.add(transportLayerData);
				return result;
			}
			int seq = 0;
			// 起始帧
			TransportLayerData transportLayerData = new TransportLayerData();
			TransportLayerData.TransportLayerIdentifierData identifierData = new TransportLayerData.TransportLayerIdentifierData();
			identifierData.setSingle(false);
			identifierData.setFinish(false);
			identifierData.setSeq(seq++);
			transportLayerData.setIdentifier(identifierData.value());
			transportLayerData.setIdentifierData(identifierData);
			transportLayerData.setPayload(Arrays.copyOfRange(byteArray, 0, mtu - 3 - 4));
			transportLayerData.setLength(transportLayerData.getPayload().length + 4);
			result.add(transportLayerData);

			byte[] toSplit = Arrays.copyOfRange(byteArray, mtu - 3 - 4, byteArray.length);
			byte[][] splitArr = ArrayUtil.split(toSplit, mtu - 3 - 4);
			for (int i = 0; i < splitArr.length; i++) {
				byte[] payload = splitArr[i];
				transportLayerData = new TransportLayerData();
				identifierData = new TransportLayerData.TransportLayerIdentifierData();
				identifierData.setSingle(false);
				identifierData.setFinish(i == splitArr.length - 1);
				identifierData.setHasAck(i == splitArr.length - 1);
				identifierData.setSeq(seq++);
				transportLayerData.setIdentifier(identifierData.value());
				transportLayerData.setIdentifierData(identifierData);
				transportLayerData.setPayload(payload);
				transportLayerData.setLength(transportLayerData.getPayload().length + 4);
				result.add(transportLayerData);
			}
			return result;
		}

		/**
		 * 应用层包内数据
		 * 
		 * @author grit
		 *
		 */
		@Setter
		@Getter
		public static class AppLayerKeyValueData implements Serializable {
			private static final long serialVersionUID = 3090088698397402626L;
			private int key;// 1字节
			private int keyHeaderReserved;// 6bit
			private AckType ackType;// 2bit
			private int keyLength;// 1字节
			private byte[] keyValue;//
			private List<HRKeyValue> hrData;// 心率数据
			private List<StepsKeyValue> stepsData;// 计步数据
			private List<SkinTemperatureKeyValue> skinTemperatureData;// 皮肤温度数据

		}

		/**
		 * 心率数据
		 */
		@Setter
		@Getter
		public static class HRKeyValue implements Serializable {
			private static final long serialVersionUID = 3090088698397402626L;
			private long timestamp;
			private int hr;
		}

		/**
		 * 计步数据
		 */
		@Setter
		@Getter
		public static class StepsKeyValue implements Serializable {
			private static final long serialVersionUID = 3090088698397402626L;
			private long startTimestamp;// 开始时间
			private long endTimestamp;// 结束时间
			private int steps;// 步数
		}

		/**
		 * 皮肤温度数据
		 */
		@Setter
		@Getter
		public static class SkinTemperatureKeyValue implements Serializable {
			private static final long serialVersionUID = 3090088698397402626L;
			private long timestamp;
			private int temperature;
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

		private static final long serialVersionUID = 3186710149661630615L;
		private int header = 0xff;
		private int identifier;
		private int length;
		private int checkSum;
		private byte[] payload;
		private TransportLayerIdentifierData identifierData;

		/**
		 * 十六进制字符串
		 * 
		 * @return 十六进制字符串
		 */
		public String toHex() {
			ByteBuf buf = null;
			try {
				this.identifier = this.getIdentifierData().value();
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeByte(this.getHeader());
				buf.writeByte(this.getIdentifier());
				this.length = this.getPayload() != null ? this.getPayload().length + 4 : 4;
				buf.writeByte(this.getLength());
				if (this.getPayload() != null) {
					buf.writeBytes(this.getPayload());
				}
				// checksum
				int checkSum = 0;
				checkSum += this.getHeader();
				checkSum += this.getIdentifier();
				checkSum += this.getLength();
				if (this.getPayload() != null) {
					for (byte b : this.getPayload()) {
						checkSum += b;
					}
				}
				this.checkSum = checkSum;
				buf.writeByte(this.getCheckSum());
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * 解析传输层数据
		 * 
		 * @param hex 十六进制字符串
		 * @return 解析结果
		 */
		public static TransportLayerData parseFromHex(String hex) {
			return parseFromByteArray(HexUtils.toByteArray(hex));
		}

		/**
		 * 解析传输层数据
		 * 
		 * @param byteArray 字节流
		 * @return 解析结果
		 */
		public static TransportLayerData parseFromByteArray(byte[] byteArray) {
			TransportLayerData data = new TransportLayerData();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(byteArray);
				data.setHeader(buf.readUnsignedByte());
				data.setIdentifier(buf.readUnsignedByte());
				short packetLength = buf.readUnsignedByte();
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(packetLength), 8, "0");
				data.setLength(Integer.parseUnsignedInt(binaryString.substring(3), 2));
				TransportLayerIdentifierData identifierData = TransportLayerIdentifierData
						.parseFromInt(data.getIdentifier());
				data.setIdentifierData(identifierData);
				if (buf.readableBytes() > 1) {
					byte[] payload = new byte[buf.readableBytes() - 1];
					buf.readBytes(payload);
					data.setPayload(payload);
				}
				data.setCheckSum(buf.readUnsignedByte());
				return data;
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * 传输层标识符字段数据
		 * 
		 * @author grit
		 *
		 */
		@Setter
		@Getter
		public static class TransportLayerIdentifierData implements Serializable {
			private static final long serialVersionUID = 8202109715729951995L;
			private int seq;// bit3-0 传输层包序号(0-F)
			private boolean hasAck;// bit5 0：没有带应答，1：带传输层ACK
			private boolean finish;// bit6 0为继续包，1为结束包
			private boolean single;// bit7 0为单包，1为多包

			public static TransportLayerIdentifierData parseFromInt(int identifier) {
				TransportLayerIdentifierData data = new TransportLayerIdentifierData();
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(identifier), 8, "0");
				data.setSingle("0".equals(binaryString.substring(0, 1)));
				data.setFinish("1".equals(binaryString.substring(1, 2)));
				data.setHasAck("1".equals(binaryString.substring(2, 3)));
				data.setSeq(Integer.parseUnsignedInt(binaryString.substring(5), 2));
				return data;
			}

			public int value() {
				StringBuilder fBuilder = new StringBuilder();
				fBuilder.append(this.isSingle() ? "0" : "1");
				fBuilder.append(this.isFinish() ? "1" : "0");
				fBuilder.append(this.isHasAck() ? "1" : "0");
				fBuilder.append("0");// 预留
				fBuilder.append(StringUtils.leftPad(Integer.toBinaryString(this.getSeq()), 4, "0"));
				return Integer.parseInt(fBuilder.toString(), 2);
			}

		}

	}

	/**
	 * 简单协议
	 */
	@Setter
	@Getter
	public static class SimpleCmd implements Serializable {
		private static final long serialVersionUID = 8002068872090890757L;
		private int header = 0xb2;// 0xb2 app-->device,0xd2 device-->app
		private int length;
		private int cmd;
		private byte[] payload;
		private int checkSum;
		private PayloadObject payloadObject;// 解析后的数据

		public static interface PayloadObject extends Serializable {
			public default byte[] toByteArray() {
				return null;
			}
		}

		/**
		 * 心率警报设置请求参数，cmd=0x09
		 */
		@Setter
		@Getter
		public static class HrWarningRequest implements PayloadObject {
			private static final long serialVersionUID = 2646234914732178670L;
			private int hrWarning;// 心率警报值，范围30-240

			@Override
			public byte[] toByteArray() {
				return new byte[] { (byte) hrWarning };
			}

		}

		/**
		 * 获取心率警报设置响应参数，cmd=0x0a
		 */
		@Setter
		@Getter
		public static class HrWarning implements PayloadObject {
			private static final long serialVersionUID = 2646234914732178670L;
			private boolean on;// 开关
			private int hrWarning;// 心率警报值，范围30-240
		}

		/**
		 * 血氧，cmd=0x22
		 */
		@Setter
		@Getter
		public static class BloodOxygen implements PayloadObject {
			private static final long serialVersionUID = 2646234914732178670L;
			private int bloodOxygen;// 血氧
		}

		/**
		 * 血氧开关，cmd=0x21
		 */
		@Setter
		@Getter
		public static class BloodOxygenSetting implements PayloadObject {
			private static final long serialVersionUID = 2646234914732178670L;
			private boolean on;// 开关
		}

		/**
		 * 设置血氧开关请求，cmd=0x20
		 */
		@Setter
		@Getter
		public static class BloodOxygenSettingRequest implements PayloadObject {
			private static final long serialVersionUID = 2646234914732178670L;
			private boolean on;// 开关
			private int seconds;// 测量时间，秒

			@Override
			public byte[] toByteArray() {
				ByteBuf buf = null;
				try {
					buf = ByteBufUtils.getDefaultByteBuf();
					buf.writeByte(this.isOn() ? 1 : 0);
					buf.writeShort(this.getSeconds());
					return ByteBufUtil.getBytes(buf);
				} catch (Exception e) {
					throw new RuntimeException(e.getMessage());
				} finally {
					ByteBufUtils.release(buf);
				}
			}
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
				if (this.getPayloadObject() != null) {
					this.payload = this.getPayloadObject().toByteArray();
				}
				this.length = this.getPayload() != null ? this.getPayload().length + 4 : 4;
				buf.writeByte(this.getHeader());
				buf.writeByte(this.getLength());
				buf.writeByte(this.getCmd());
				if (this.getPayload() != null) {
					buf.writeBytes(this.getPayload());
				}
				// checksum
				int checkSum = 0;
				checkSum += this.getHeader();
				checkSum += this.getLength();
				checkSum += this.getCmd();
				if (this.getPayload() != null) {
					for (byte b : this.getPayload()) {
						checkSum += b;
					}
				}
				this.checkSum = checkSum;
				buf.writeByte(this.getCheckSum());
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * 解析数据
		 * 
		 * @param hex 十六进制字符串
		 * @return 解析结果
		 */
		public static SimpleCmd parseFromHex(String hex) {
			return parseFromByteArray(HexUtils.toByteArray(hex));
		}

		/**
		 * 解析数据
		 * 
		 * @param byteArray 字节流
		 * @return 解析结果
		 */
		public static SimpleCmd parseFromByteArray(byte[] byteArray) {
			SimpleCmd data = new SimpleCmd();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(byteArray);
				data.setHeader(buf.readUnsignedByte());
				data.setLength(buf.readUnsignedByte());
				data.setCmd(buf.readUnsignedByte());
				if (buf.readableBytes() > 1) {
					byte[] payload = new byte[buf.readableBytes() - 1];
					buf.readBytes(payload);
					data.setPayload(payload);
					switch (data.getCmd()) {
					// 获取心率警报值
					case 0x0a: {
						HrWarning payloadObject = new HrWarning();
						payloadObject.setOn(payload[0] == 0x01);
						payloadObject.setHrWarning(Byte.toUnsignedInt(payload[1]));
						data.setPayloadObject(payloadObject);
						break;
					}
					// 血氧开关
					case 0x21: {
						BloodOxygenSetting payloadObject = new BloodOxygenSetting();
						payloadObject.setOn(payload[0] == 0x01);
						data.setPayloadObject(payloadObject);
						break;
					}
					// 血氧
					case 0x22: {
						BloodOxygen payloadObject = new BloodOxygen();
						payloadObject.setBloodOxygen(Byte.toUnsignedInt(payload[0]));
						data.setPayloadObject(payloadObject);
						break;
					}
					default:
						break;
					}

				}
				data.setCheckSum(buf.readUnsignedByte());
				return data;
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

	}

	/**
	 * 实时心率数据
	 */
	@Setter
	@Getter
	public static class RealTimeHeartRate implements Serializable {
		private static final long serialVersionUID = 8002068872090890757L;
		private int length;// 心率数据占的字节数
		private boolean supportCal;// 支持能量消耗检测
		private boolean supportRRInterval;// 支持RR间隔检测
		private int hr;// 心率
		private int cal;// 能量消耗
		private List<Integer> rrInterval;// RR间隔

		/**
		 * 十六进制字符串
		 * 
		 * @return 十六进制字符串
		 */
		public String toHex() {
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeByte(this.getLength());
				buf.writeByte(this.getHr());
				return ByteBufUtil.hexDump(buf);
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

		/**
		 * 解析数据
		 * 
		 * @param hex 十六进制字符串
		 * @return 实时心率
		 */
		public static RealTimeHeartRate parseFromHex(String hex) {
			return parseFromByteArray(HexUtils.toByteArray(hex));
		}

		/**
		 * 解析数据
		 * 
		 * @param byteArray 字节流
		 * @return 实时心率
		 */
		public static RealTimeHeartRate parseFromByteArray(byte[] byteArray) {
			RealTimeHeartRate data = new RealTimeHeartRate();
			ByteBuf buf = null;
			try {
				buf = ByteBufUtils.getDefaultByteBuf();
				buf.writeBytes(byteArray);
				short flags = buf.readUnsignedByte();
				String binaryString = StringUtils.leftPad(Integer.toBinaryString(flags), 8, "0");
				String lengthFlag = binaryString.substring(7, 8);
				String calFlag = binaryString.substring(4, 5);
				String rrFlag = binaryString.substring(3, 4);
				data.setLength(lengthFlag.equals("1") ? 2 : 1);
				data.setSupportCal(calFlag.equals("1"));
				data.setSupportRRInterval(rrFlag.equals("1"));
				data.setHr(data.getLength() == 1 ? buf.readUnsignedByte() : buf.readUnsignedShortLE());
				if (data.isSupportCal() && buf.readableBytes() >= 2) {
					data.setCal(buf.readUnsignedShortLE());
				}
				if (data.isSupportRRInterval() && buf.readableBytes() > 0) {
					List<Integer> rrInterval = new ArrayList<Integer>();
					data.setRrInterval(rrInterval);
					while (buf.readableBytes() > 0) {
						rrInterval.add(buf.readUnsignedShortLE());
					}
				}
				return data;
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(buf);
			}
		}

	}

}
