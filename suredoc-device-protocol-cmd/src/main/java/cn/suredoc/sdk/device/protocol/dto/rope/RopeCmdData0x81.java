package cn.suredoc.sdk.device.protocol.dto.rope;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * 开始跳绳
 */
@Setter
@Getter
public class RopeCmdData0x81 extends RopeCmdData {
	/**
	 * 跳绳模式 0：倒计时模式；1.倒计数模式；2.自由跳模式；3.一分钟跳绳模式
	 */
	private int mode;
	/**
	 * 倒计时跳:设置倒计时秒数;倒计数跳:设置倒计次次数;
	 */
	private Integer setting;
	/**
	 * 时间戳，秒
	 */
	private long time;
	/**
	 * 倒计秒数
	 */
	private int delay;

	@Override
	public int getCmd() {
		return 0x81;
	}

	public static RopeCmdData0x81 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x81 data = new RopeCmdData0x81();
			data.setHead(cmdData.getHead());
			data.setProtocolVersion(cmdData.getProtocolVersion());
			data.setLength(cmdData.getLength());
			data.setVerifyCode(cmdData.getVerifyCode());

			data.setMode(buf.readUnsignedByte());
			data.setSetting((int) buf.readShortLE());
			data.setTime(buf.readUnsignedIntLE());
			data.setDelay((int) buf.readShortLE());
			return data;
		} catch (Exception e) {
			throw new RuntimeException("data is invalid");
		} finally {
			ByteBufUtils.release(buf);
		}
	}

	public String toHex() {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeByte(this.getMode());
			buf.writeShortLE(this.getSetting());
			buf.writeIntLE((int) this.getTime());
			buf.writeShortLE(this.getDelay());
			this.setPayload(ByteBufUtil.getBytes(buf));
			return super.toHex();
		} catch (Exception e) {
			throw new RuntimeException("data is invalid");
		} finally {
			ByteBufUtils.release(buf);
		}
	}

	@Override
	public Integer getLength() {
		return 9;
	}

	@Override
	public int getProtocolVersion() {
		return 0xa0;
	}

}
