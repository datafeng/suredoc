package cn.suredoc.sdk.device.protocol.dto.rope;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * 同步时间
 */
@Setter
@Getter
public class RopeCmdData0x80 extends RopeCmdData {

	/**
	 * 时间戳，秒
	 */
	private long time;
	/**
	 * 时区,单位：分钟，最高位为1表示负 数，0表示正数
	 */
	private int timezone;

	@Override
	public int getCmd() {
		return 0x80;
	}

	public static RopeCmdData0x80 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x80 data = new RopeCmdData0x80();
			data.setHead(cmdData.getHead());
			data.setProtocolVersion(cmdData.getProtocolVersion());
			data.setLength(cmdData.getLength());
			data.setVerifyCode(cmdData.getVerifyCode());

			data.setTime(buf.readUnsignedIntLE());
			data.setTimezone(buf.readShortLE());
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
			buf.writeIntLE((int) this.getTime());
			buf.writeShortLE(this.getTimezone());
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
		return 6;
	}

	@Override
	public int getProtocolVersion() {
		return 0xa0;
	}

}
