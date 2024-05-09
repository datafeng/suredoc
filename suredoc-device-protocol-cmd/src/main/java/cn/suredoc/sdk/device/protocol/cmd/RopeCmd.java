package cn.suredoc.sdk.device.protocol.cmd;

import java.io.InputStream;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipFile;

import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;

import com.alibaba.fastjson.JSONObject;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.ZipUtil;
import cn.suredoc.sdk.device.protocol.base.utils.ByteBufUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * 跳绳指令
 * 
 * @author grit
 *
 */
public class RopeCmd {
	/**
	 * 基站-->跳绳 读取跳绳固件版本
	 */
	public static final String ROPE_FIRMWARE_CHARACTERISTIC_UUID = "00002a26-0000-1000-8000-00805f9b34fb";
	/**
	 * 基站-->跳绳 跳绳主服务UUID
	 */
	public static final String ROPE_MAIN_SERVICE_UUID = "0000ffd0-0000-1000-8000-00805f9b34fb";
	/**
	 * 基站-->跳绳 写入跳绳数据主通道
	 */
	public static final String ROPE_WRITE_CHARACTERISTIC_UUID = "0000ffd1-0000-1000-8000-00805f9b34fb";
	/**
	 * 跳绳-->基站 跳绳数据通知主通道
	 */
	public static final String ROPE_NOTIFY_CHARACTERISTIC_UUID = "0000ffd2-0000-1000-8000-00805f9b34fb";
	/**
	 * 基站-->跳绳 文件传输协议控制命令通道
	 */
	public static final String ROPE_CONTROL_WRITE_CHARACTERISTIC_UUID = "0000fec1-0000-1000-8000-00805f9b34fb";
	/**
	 * 跳绳-->基站 文件传输协议控制命令通知通道
	 */
	public static final String ROPE_CONTROL_NOTIFY_CHARACTERISTIC_UUID = "0000fec2-0000-1000-8000-00805f9b34fb";
	/**
	 * 基站-->跳绳 文件传输协议文件内容发送通道
	 */
	public static final String ROPE_FILE_WRITE_CHARACTERISTIC_UUID = "0000fec3-0000-1000-8000-00805f9b34fb";
	/**
	 * 基站<-->跳绳 文件传输协议控制命令通道（旧版）
	 */
	public static final String ROPE_OLD_WRITE_NOTIFY_CHARACTERISTIC_UUID = "00005631-55aa-efde-2323-985feabcd512";
	/**
	 * 基站-->跳绳 文件传输协议文件内容发送通道（旧版）
	 */
	public static final String ROPE_OLD_FILE_WRITE_CHARACTERISTIC_UUID = "00005632-55aa-efde-2323-985feabcd512";

	@Setter
	@Getter
	public static class OtaFileInfo {
		private BigInteger applicationVersion;
		private Integer projectNumber;
		private Integer deviceType;
		private Integer firmwareCrc16;
		private Integer fileSize;
		private InputStream binFileInputStream;

	}

	/**
	 * 跳绳清零指令
	 * 
	 * @param mode    模式，0：倒计时跳，1：倒计数跳，2：自由跳
	 * @param setting 设置的倒计时跳时间/倒计时跳次数
	 * @param delay   延迟清零时间：单位秒
	 * @return
	 */
	public static String generateRopeStartCmd(int mode, int setting, int delay) {
		// 倒计时跳 FCA05203810900003C00CDC698610000
		// 自由跳 FCA09902810900023C0011C798610000
		ByteBuf cmdByteBuf = null;
		ByteBuf byteBuf = null;
		try {
			cmdByteBuf = ByteBufUtils.getDefaultByteBuf();
			cmdByteBuf.writeByte(0x81);
			cmdByteBuf.writeShortLE(9);
			// 模式，0：倒计时跳，1：倒计数跳，2：自由跳
			cmdByteBuf.writeByte(mode);
			cmdByteBuf.writeShortLE(setting);
			cmdByteBuf.writeIntLE((int) (System.currentTimeMillis() / 1000));
			cmdByteBuf.writeShortLE(delay);

			byte[] bytes = ByteBufUtil.getBytes(cmdByteBuf);
			int verifyCode = 0;
			String cmdHex = HexUtils.toHex(bytes);
			for (int i = 0; i < bytes.length; i++) {
				String v = cmdHex.substring(i * 2, i * 2 + 2);
				int intv = Integer.valueOf(v, 16);
				verifyCode += intv;
			}
			byteBuf = ByteBufUtils.getDefaultByteBuf();
			byteBuf.writeByte(0xfc);
			byteBuf.writeByte(0xa0);
			byteBuf.writeShortLE(verifyCode & 0xffff);
			byteBuf.writeBytes(bytes);
			byte[] resultBytes = ByteBufUtil.getBytes(byteBuf);
			return HexUtils.toHex(resultBytes);
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		} finally {
			ByteBufUtils.release(cmdByteBuf);
			ByteBufUtils.release(byteBuf);
		}
	}

	/**
	 * OTA 文件信息
	 * 
	 * @return
	 */
	public static OtaFileInfo getOtaFileInfo(ZipFile zipFile) {
		InputStream inputStream = null;
		InputStream binFileInputStream = null;
		try {
			inputStream = ZipUtil.get(zipFile, "manifest.json");
			byte[] byteArray = IOUtils.toByteArray(inputStream);
			String json = new String(byteArray);
			JSONObject jsonObject = JSONObject.parseObject(json);
			JSONObject application = jsonObject.getJSONObject("manifest").getJSONObject("application");
			String binFile = application.getString("bin_file");
			binFileInputStream = ZipUtil.get(zipFile, binFile);
			JSONObject initPacketData = application.getJSONObject("init_packet_data");
			BigInteger applicationVersion = initPacketData.getBigInteger("application_version");
			Integer projectNumber = initPacketData.getInteger("project_number");
			Integer deviceType = initPacketData.getInteger("device_type");
			Integer firmwareCrc16 = initPacketData.getInteger("firmware_crc16");

			Integer fileSize = binFileInputStream.available();
			OtaFileInfo otaHeaderInfo = new OtaFileInfo();
			otaHeaderInfo.setDeviceType(deviceType);
			otaHeaderInfo.setFileSize(fileSize);
			otaHeaderInfo.setFirmwareCrc16(firmwareCrc16);
			otaHeaderInfo.setProjectNumber(projectNumber);
			otaHeaderInfo.setApplicationVersion(applicationVersion);
			otaHeaderInfo.setBinFileInputStream(binFileInputStream);
			return otaHeaderInfo;
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		}

	}

	/**
	 * OTA 文件信息（0x02）
	 * 
	 * @param fileType OTA文件类型，0:应用文件，1：bootloader 文件
	 * @param size     OTA文件大小
	 * @param prnn     预留：0
	 * @return
	 */
	public static String generateOtaInfoCmd(ZipFile zipFile, int fileType, int prnn) {
		ByteBuf cmdByteBuf = null;
		ByteBuf byteBuf = null;
		OtaFileInfo otaFileInfo = getOtaFileInfo(zipFile);
		if (otaFileInfo == null) {
			throw new RuntimeException("OTA file is invalid.");
		}
		try {
			cmdByteBuf = ByteBufUtils.getDefaultByteBuf();
			cmdByteBuf.writeByte(0x02);
			cmdByteBuf.writeShortLE(15);
			cmdByteBuf.writeByte(fileType);
			cmdByteBuf.writeIntLE(otaFileInfo.getFileSize());
			cmdByteBuf.writeShortLE(otaFileInfo.getDeviceType());
			cmdByteBuf.writeShortLE(0);
			cmdByteBuf.writeShortLE(otaFileInfo.getApplicationVersion().intValue());
			cmdByteBuf.writeShortLE(otaFileInfo.getFirmwareCrc16());
			cmdByteBuf.writeShortLE(prnn);

			byte[] bytes = ByteBufUtil.getBytes(cmdByteBuf);
			int verifyCode = 0;
			String cmdHex = HexUtils.toHex(bytes);
			for (int i = 0; i < bytes.length; i++) {
				String v = cmdHex.substring(i * 2, i * 2 + 2);
				int intv = Integer.valueOf(v, 16);
				verifyCode += intv;
			}
			byteBuf = ByteBufUtils.getDefaultByteBuf();
			byteBuf.writeByte(0x55);
			byteBuf.writeByte(0xa0);
			byteBuf.writeShortLE(verifyCode & 0xffff);
			byteBuf.writeBytes(bytes);
			byte[] resultBytes = ByteBufUtil.getBytes(byteBuf);
			return HexUtils.toHex(resultBytes);
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		} finally {
			ByteBufUtils.release(cmdByteBuf);
			ByteBufUtils.release(byteBuf);
		}
	}

	/**
	 * 文件传输完成（0x10）
	 * 
	 * @param fileType 1：字符串文件； 2：OTA 文件； 3：图库文件；
	 * @return
	 */
	public static String generateFileSendFinishCmd(int fileType) {
		ByteBuf cmdByteBuf = null;
		ByteBuf byteBuf = null;
		try {
			cmdByteBuf = ByteBufUtils.getDefaultByteBuf();
			cmdByteBuf.writeByte(0x10);
			cmdByteBuf.writeShortLE(15);
			cmdByteBuf.writeByte(fileType);

			byte[] bytes = ByteBufUtil.getBytes(cmdByteBuf);
			int verifyCode = 0;
			String cmdHex = HexUtils.toHex(bytes);
			for (int i = 0; i < bytes.length; i++) {
				String v = cmdHex.substring(i * 2, i * 2 + 2);
				int intv = Integer.valueOf(v, 16);
				verifyCode += intv;
			}
			byteBuf = ByteBufUtils.getDefaultByteBuf();
			byteBuf.writeByte(0x55);
			byteBuf.writeByte(0xa0);
			byteBuf.writeShortLE(verifyCode & 0xffff);
			byteBuf.writeBytes(bytes);
			byte[] resultBytes = ByteBufUtil.getBytes(byteBuf);
			return HexUtils.toHex(resultBytes);
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		} finally {
			ByteBufUtils.release(cmdByteBuf);
			ByteBufUtils.release(byteBuf);
		}
	}

	public static List<String> splitCmd(byte[] cmd) {
		int mtu = 20;
		byte[][] blobBytesArray = null;
		if (cmd.length > mtu) {
			byte[] first = Arrays.copyOfRange(cmd, 0, mtu);
			blobBytesArray = ArrayUtil.split(Arrays.copyOfRange(cmd, mtu, cmd.length), mtu - 1);
			blobBytesArray = ArrayUtil.insert(blobBytesArray, 0, first);
		} else {
			blobBytesArray = new byte[1][];
			blobBytesArray[0] = cmd;
		}
		List<String> result = new ArrayList<>();
		for (int x = 0; x < blobBytesArray.length; x++) {
			StringBuilder sb = new StringBuilder();
			String blobData = HexUtil.encodeHexStr(blobBytesArray[x]);
			if (x > 0) {
				sb.append(StringUtils.leftPad(Integer.toHexString(x), 2, "0"));
			}
			sb.append(blobData);
			result.add(sb.toString());
		}
		return result;
	}

	public static RopeCmd parseFromHex(String hex) {
		// FCA07B00010B00003C000000000000330000
		return null;
	}

	public static class OldOta {
		/**
		 * 开始 OTA（0x01）
		 * 
		 * @return
		 */
		public static String generate0x01Cmd() {
			return "0104";
		}

		/**
		 * 发送 OTA 头信息（0x02）
		 * 
		 * @param cmd 0：发送头信息； 1：头信息发送完成
		 * @return
		 */
		public static String generate0x02Cmd(int cmd) {
			return cmd == 0 ? "0200" : "0201";
		}

		/**
		 * 使设备进入 OTA 文件接收模式（0x03）
		 * 
		 * @return
		 */
		public static String generate0x03Cmd() {
			return "03";
		}

		/**
		 * 使设备自校验 OTA 文件的有效性（0x04）
		 * 
		 * @return
		 */
		public static String generate0x04Cmd() {
			return "04";
		}

		/**
		 * 使设备激活 OTA 文件并复位（0x05）
		 * 
		 * @return
		 */
		public static String generate0x05Cmd() {
			return "05";
		}

		/**
		 * 复位设备（0x06）
		 * 
		 * @return
		 */
		public static String generate0x06Cmd() {
			return "06";
		}

		/**
		 * OTA 文件大小
		 * 
		 * @param fileSize 文件大小
		 * @return
		 */
		public static String generateOtaFileSizeCmd(int fileSize) {
			ByteBuf cmdByteBuf = null;
			try {
				cmdByteBuf = ByteBufUtils.getDefaultByteBuf();
				cmdByteBuf.writeIntLE(0);
				cmdByteBuf.writeIntLE(0);
				cmdByteBuf.writeIntLE(fileSize);

				byte[] bytes = ByteBufUtil.getBytes(cmdByteBuf);
				return HexUtils.toHex(bytes);
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(cmdByteBuf);
			}
		}

		/**
		 * OTA头信息
		 * 
		 * @param projectNumber
		 * @param applicationVersion
		 * @param firmwareCrc16
		 * @return
		 */
		public static String generateOtaHeaderInfoCmd(int projectNumber, int applicationVersion, int firmwareCrc16) {
			ByteBuf cmdByteBuf = null;
			try {
				cmdByteBuf = ByteBufUtils.getDefaultByteBuf();
				cmdByteBuf.writeShortLE(1);
				cmdByteBuf.writeShortLE(projectNumber);
				cmdByteBuf.writeIntLE(applicationVersion);
				cmdByteBuf.writeShortLE(1);
				cmdByteBuf.writeShortLE(0xfffe);
				cmdByteBuf.writeShortLE(firmwareCrc16);
				byte[] bytes = ByteBufUtil.getBytes(cmdByteBuf);
				return HexUtils.toHex(bytes);
			} catch (Exception e) {
				throw new RuntimeException(e.getMessage());
			} finally {
				ByteBufUtils.release(cmdByteBuf);
			}
		}
	}
}
