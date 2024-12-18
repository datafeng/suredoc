package cn.suredoc.sdk.device.protocol.dto.rope;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import cn.hutool.core.util.ArrayUtil;
import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd.RopeLinkLayerData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * 跳绳指令
 */
@Slf4j
@Setter
@Getter
public class RopeCmdData {
	/**
	 * 包头
	 */
	private int head = 0xfc;
	/**
	 * 协议版本
	 */
	private int protocolVersion = 0xa0;
	/**
	 * 校验码
	 */
	private int verifyCode;
	/**
	 * 命令字
	 */
	private int cmd;
	/**
	 * 数据长度
	 */
	private Integer length;
	/**
	 * 数据内容
	 */
	private byte[] payload;

	/**
	 * 十六进制字符串
	 * 
	 * @return 十六进制字符串
	 */
	public String toHex() {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeByte(this.getHead());
			buf.writeByte(this.getProtocolVersion());
			buf.writeShortLE(RopeCmd.getVerifyCode(this.getCmd(), this.getPayload()));
			buf.writeByte(this.getCmd());
			buf.writeShortLE(this.getLength());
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

	/**
	 * 字节流
	 * 
	 * @return 字节流
	 */
	public byte[] toByteArray() {
		return HexUtils.toByteArray(this.toHex());
	}

	public static RopeCmdData parseFromHex(String hex) {
		ByteBuf buf = null;
		try {
			buf = ByteBufUtils.getDefaultByteBuf();
			buf.writeBytes(HexUtils.toByteArray(hex));
			RopeCmdData data = new RopeCmdData();
			data.setHead(buf.readUnsignedByte());
			data.setProtocolVersion(buf.readUnsignedByte());
			data.setVerifyCode(buf.readUnsignedShortLE());
			data.setCmd(buf.readUnsignedByte());
			data.setLength(buf.readUnsignedShortLE());
			if (buf.readableBytes() > 0) {
				byte[] payload = new byte[buf.readableBytes()];
				buf.readBytes(payload);
				data.setPayload(payload);
			}
			if (data.getCmd() == 0x01) {
				return RopeCmdData0x01.from(data);
			}
			if (data.getCmd() == 0x02) {
				return RopeCmdData0x02.from(data);
			}
			if (data.getCmd() == 0x03) {
				return RopeCmdData0x03.from(data);
			}
			return data;
		} catch (Exception e) {
			throw new RuntimeException("data is invalid");
		} finally {
			ByteBufUtils.release(buf);
		}
	}

	public static RopeCmdData parseFromLinkLayerData(List<RopeLinkLayerData> linkLayerDataList) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		for (int i = 0; i < linkLayerDataList.size(); i++) {
			RopeLinkLayerData linkLayerData = linkLayerDataList.get(i);
			log.info("linkLayerData payload hex:" + HexUtils.toHex(linkLayerData.getPayload()));
			log.info("linkLayerData hex:" + linkLayerData.toHex());
			if (i == 0) {
				ByteBuf buf = null;
				try {
					buf = ByteBufUtils.getDefaultByteBuf();
					buf.writeByte(linkLayerData.getHead());
					buf.writeByte(linkLayerData.getProtocolVersion());
					buf.writeShortLE(linkLayerData.getVerifyCode());
					buf.writeByte(linkLayerData.getCmd());
					buf.writeShortLE(linkLayerData.getLength());
					out.write(ByteBufUtil.getBytes(buf));
					out.flush();
				} catch (Exception e) {
					throw new RuntimeException("data is invalid");
				} finally {
					ByteBufUtils.release(buf);
				}
			}
			if (linkLayerData.getPayload() != null) {
				try {
					out.write(linkLayerData.getPayload());
					out.flush();
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
		}
		return parseFromHex(HexUtils.toHex(out.toByteArray()));
	}

	/**
	 * 转换为链路层数据包
	 * 
	 * @param mtu mtu
	 * @return 链路层数据包
	 */
	public List<RopeLinkLayerData> toLinkLayerData(int mtu) {
		List<RopeLinkLayerData> result = new ArrayList<>();
		byte[] byteArray = this.toByteArray();
		// 不用分帧
		if (byteArray.length + 7 <= mtu - 3) {
			RopeLinkLayerData linkLayerData = new RopeLinkLayerData();
			linkLayerData.setPayload(byteArray);
			linkLayerData.setLength(linkLayerData.getPayload().length);
			result.add(linkLayerData);
			return result;
		}
		int seq = 0;
		// 起始帧
		RopeLinkLayerData linkLayerData = new RopeLinkLayerData();
		linkLayerData.setPayload(Arrays.copyOfRange(byteArray, 0, mtu - 3 - 7));
		linkLayerData.setHead(this.getHead());
		linkLayerData.setCmd(this.getCmd());
		linkLayerData.setLength(this.getLength());
		linkLayerData.setProtocolVersion(this.getProtocolVersion());
		linkLayerData.setVerifyCode(RopeCmd.getVerifyCode(this.getCmd(), this.getPayload()));
		result.add(linkLayerData);

		byte[] toSplit = Arrays.copyOfRange(byteArray, mtu - 3 - 7, byteArray.length);
		byte[][] splitArr = ArrayUtil.split(toSplit, mtu - 3 - 1);
		for (int i = 0; i < splitArr.length; i++) {
			byte[] payload = splitArr[i];
			linkLayerData = new RopeLinkLayerData();
			linkLayerData.setPayload(payload);
			linkLayerData.setSeq(seq++);
			result.add(linkLayerData);
		}
		return result;
	}

	public String success() {
		return null;
	}
}
