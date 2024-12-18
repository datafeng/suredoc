package cn.suredoc.sdk.device.protocol.dto.rope;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * 停止跳绳
 */
@Setter
@Getter
public class RopeCmdData0x82 extends RopeCmdData {
	/**
	 * 预留
	 */
	private int reserve;

	@Override
	public int getCmd() {
		return 0x82;
	}

	public static RopeCmdData0x82 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x82 data = new RopeCmdData0x82();
			data.setHead(cmdData.getHead());
			data.setProtocolVersion(cmdData.getProtocolVersion());
			data.setLength(cmdData.getLength());
			data.setVerifyCode(cmdData.getVerifyCode());
			
			data.setReserve(buf.readByte());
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
			buf.writeByte(this.getReserve());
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
		return 1;
	}

	@Override
	public int getProtocolVersion() {
		return 0xa0;
	}

}
