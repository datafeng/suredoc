package cn.suredoc.sdk.device.protocol.dto.rope;

import java.util.ArrayList;
import java.util.List;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * 跳绳结果数据
 */
@Setter
@Getter
public class RopeCmdData0x02 extends RopeCmdData {

	/**
	 * 时间戳，秒
	 */
	private long time;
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
	 * 平均频次
	 */
	private int avgFrequency;
	/**
	 * 最快频次
	 */
	private int fastestFrequency;
	/**
	 * 最大连跳次数
	 */
	private int mostNums;
	/**
	 * 绊绳次数, 最大记录50次
	 */
	private int tripNums;
	/**
	 * 连续跳绳时长与次数记录
	 */
	private List<TimeNumsDto> timeNums;

	/**
	 * 有效运动时长，单位：秒
	 */
	private int seconds;

	/**
	 * 包索引，新数据包自增1，重发包不自增，自增至0xFF后归0
	 */
	private Integer index;

	@Override
	public int getCmd() {
		return 0x02;
	}

	@Setter
	@Getter
	public static class TimeNumsDto {
		/**
		 * 跳绳时长 单位：秒
		 */
		private int time;
		/**
		 * 跳绳次数
		 */
		private int nums;
	}

	public static RopeCmdData0x02 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x02 data = new RopeCmdData0x02();
			data.setHead(cmdData.getHead());
			data.setProtocolVersion(cmdData.getProtocolVersion());
			data.setLength(cmdData.getLength());
			data.setVerifyCode(cmdData.getVerifyCode());

			data.setTime(buf.readUnsignedIntLE());
			data.setMode(buf.readUnsignedByte());
			data.setSetting(buf.readUnsignedShortLE());
			data.setTotalTime(buf.readUnsignedShortLE());
			data.setNums(buf.readUnsignedShortLE());
			data.setAvgFrequency(buf.readUnsignedShortLE());
			data.setFastestFrequency(buf.readUnsignedShortLE());
			data.setMostNums(buf.readUnsignedShortLE());
			data.setTripNums(buf.readUnsignedByte());
			List<TimeNumsDto> timeNumsList = new ArrayList<>();
			data.setTimeNums(timeNumsList);
			while (buf.readableBytes() > 3) {
				TimeNumsDto timeNums = new TimeNumsDto();
				timeNums.setTime(buf.readUnsignedShortLE());
				timeNums.setNums(buf.readUnsignedShortLE());
				timeNumsList.add(timeNums);
			}
			data.setSeconds(buf.readUnsignedShortLE());
			if (buf.readableBytes() > 0) {
				data.setIndex((int) buf.readUnsignedByte());
			}
			return data;
		} catch (Exception e) {
			throw new RuntimeException(e);
		} finally {
			ByteBufUtils.release(buf);
		}
	}

	public String success() {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeByte(this.getHead());
			buf.writeByte(this.getProtocolVersion());
			byte[] payload = this.getIndex() == null ? new byte[] { 0 } : new byte[] { 0, this.getIndex().byteValue() };
			buf.writeShortLE(RopeCmd.getVerifyCode(this.getCmd(), payload));
			buf.writeByte(this.getCmd());
			buf.writeShortLE(payload.length);
			buf.writeBytes(payload);
			return ByteBufUtil.hexDump(buf);
		} catch (Exception e) {
			throw new RuntimeException("data is invalid");
		} finally {
			ByteBufUtils.release(buf);
		}
	}

}
