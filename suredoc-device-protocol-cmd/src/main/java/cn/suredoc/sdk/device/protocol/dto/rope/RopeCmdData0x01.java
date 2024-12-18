package cn.suredoc.sdk.device.protocol.dto.rope;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import lombok.Getter;
import lombok.Setter;

/**
 * 跳绳实时数据
 */
@Setter
@Getter
public class RopeCmdData0x01 extends RopeCmdData {
	/**
	 * 跳绳模式 0：倒计时模式；1.倒计数模式；2.自由跳模式；3.一分钟跳绳模式
	 */
	private int mode;
	/**
	 * 倒计时跳:设置倒计时秒数;倒计数跳:设置倒计次次数;
	 */
	private Integer setting;
	/**
	 * 跳绳总时长 单位：秒
	 */
	private int totalTime;
	/**
	 * 跳绳次数
	 */
	private int nums;
	/**
	 * 绊绳次数, 最大记录50次
	 */
	private int tripNums;

	/**
	 * 有效运动时长，单位：秒
	 */
	private int seconds;

	/**
	 * 电池电量百分比
	 */
	private int batteryPercent;

	@Override
	public int getCmd() {
		return 0x01;
	}

	public static RopeCmdData0x01 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x01 data = new RopeCmdData0x01();
			data.setHead(cmdData.getHead());
			data.setProtocolVersion(cmdData.getProtocolVersion());
			data.setLength(cmdData.getLength());
			data.setVerifyCode(cmdData.getVerifyCode());

			data.setMode(buf.readUnsignedByte());
			data.setSetting(buf.readUnsignedShortLE());
			data.setTotalTime(buf.readUnsignedShortLE());
			data.setNums(buf.readUnsignedShortLE());
			data.setTripNums(buf.readUnsignedByte());
			data.setBatteryPercent(buf.readUnsignedByte());
			data.setSeconds(buf.readUnsignedShortLE());
			return data;
		} catch (Exception e) {
			throw new RuntimeException("data is invalid");
		} finally {
			ByteBufUtils.release(buf);
		}
	}

}
