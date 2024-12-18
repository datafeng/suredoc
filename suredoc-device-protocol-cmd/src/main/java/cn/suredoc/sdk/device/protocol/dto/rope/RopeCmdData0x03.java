package cn.suredoc.sdk.device.protocol.dto.rope;

import java.util.ArrayList;
import java.util.List;

import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import io.netty.buffer.ByteBuf;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * 跳绳历史数据
 */
@Slf4j
@Setter
@Getter
public class RopeCmdData0x03 extends RopeCmdData0x02 {

	@Override
	public int getCmd() {
		return 0x03;
	}

	public static RopeCmdData0x03 from(RopeCmdData cmdData) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			log.info("cmdData payload hex:" + HexUtils.toHex(cmdData.getPayload()));
			buf.writeBytes(cmdData.getPayload());
			RopeCmdData0x03 data = new RopeCmdData0x03();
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
}
