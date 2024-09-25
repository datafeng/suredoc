package cn.suredoc.sdk.device.protocol.di.client;

import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipFile;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONValidator;
import com.alibaba.fastjson.JSONValidator.Type;

import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.HttpClientUtils;
import cn.suredoc.sdk.device.protocol.base.utils.MacUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.LinkLayerData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd.OtaFileInfo;
import cn.suredoc.sdk.device.protocol.di.api.IACService;
import cn.suredoc.sdk.device.protocol.di.model.ACAccessToken;
import cn.suredoc.sdk.device.protocol.di.model.DeviceConnectionState;
import cn.suredoc.sdk.device.protocol.di.model.GatewayStatus;
import cn.suredoc.sdk.device.protocol.di.model.OpenScanParams;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * 基站数据采集客户端
 * 
 * @author grit
 *
 */
@Slf4j
public class DIClient {
	/**
	 * 打开通知要写入的数据
	 */
	public static final String OPEN_NOTIFY_VALUE = "0100";
	/**
	 * 打开通知要写入的数据(需ACK)
	 */
	public static final String OPEN_INDICATION_VALUE = "0200";
	/**
	 * 关闭通知要写入的数据
	 */
	public static final String CLOSE_NOTIFY_VALUE = "0000";
	private String acUrl;
	private String gatewayUrl;
	private DIClientType type;
	private IACService acService;
	// 线程池
	private static final ExecutorService threadPool = Executors.newFixedThreadPool(4);
	// 每个网关的线程
	private static final Map<String, ExecutorService> gatewaySingleThread = new ConcurrentHashMap<>();

	public enum DIClientType {
		/**
		 * AC管理
		 */
		AC,
		/**
		 * 本地网关
		 */
		LOCAL
	}

	/**
	 * 
	 * @param gatewayUrl 本地网关地址
	 */
	public DIClient(String gatewayUrl) {
		if (StringUtils.isEmpty(gatewayUrl)) {
			throw new IllegalArgumentException("gatewayUrl is required.");
		}
		this.type = DIClientType.LOCAL;
		this.gatewayUrl = gatewayUrl;
	}

	/**
	 * 
	 * @param acUrl     AC地址
	 * @param acService AC服务
	 */
	public DIClient(String acUrl, IACService acService) {
		if (StringUtils.isEmpty(acUrl)) {
			throw new IllegalArgumentException("acUrl is required.");
		}
		if (acService == null) {
			throw new IllegalArgumentException("acService is required.");
		}
		this.type = DIClientType.AC;
		this.acUrl = acUrl;
		this.acService = acService;
	}

	@Setter
	@Getter
	public static class DIClientBuilder {

		private String gatewayUrl;
		private String acUrl;
		private DIClientType type;
		private IACService acService;

		public DIClientBuilder acUrl(String acUrl) {
			this.acUrl = acUrl;
			this.type = DIClientType.AC;
			return this;
		}

		public DIClientBuilder gatewayUrl(String gatewayUrl) {
			this.gatewayUrl = gatewayUrl;
			this.type = DIClientType.LOCAL;
			return this;
		}

		public DIClientBuilder acService(IACService acService) {
			this.acService = acService;
			this.type = DIClientType.AC;
			return this;
		}

		public DIClient build() {
			if (this.type == null) {
				throw new IllegalArgumentException("acUrl or gatewayUrl is required.");
			}
			if (this.type == DIClientType.AC) {
				return new DIClient(this.acUrl, this.acService);
			} else if (this.type == DIClientType.LOCAL) {
				return new DIClient(this.gatewayUrl);
			}
			return null;
		}

	}

	/**
	 * 网关任务线程
	 * 
	 * @param gatewayMac 基站MAC地址
	 * @return 网关任务线程
	 */
	public static ExecutorService getThread(String gatewayMac) {
		ExecutorService executorService = gatewaySingleThread.get(gatewayMac);
		if (executorService == null || executorService.isShutdown()) {
			executorService = Executors.newSingleThreadExecutor();
			gatewaySingleThread.put(gatewayMac, executorService);
		}
		return executorService;
	}

	public String getAcUrl() {
		return acUrl;
	}

	public void setAcUrl(String acUrl) {
		this.acUrl = acUrl;
	}

	public String getGatewayUrl() {
		return gatewayUrl;
	}

	public void setGatewayUrl(String gatewayUrl) {
		this.gatewayUrl = gatewayUrl;
	}

	public DIClientType getType() {
		return type;
	}

	public void setType(DIClientType type) {
		this.type = type;
	}

	public IACService getAcService() {
		return acService;
	}

	public void setAcService(IACService acService) {
		this.acService = acService;
	}

	/**
	 * 获取AC访问令牌
	 * 
	 * @return AC访问令牌
	 */
	protected String getAccessToken() {
		return this.acService.getAccessToken(this.acUrl);
	}

	/**
	 * 客户端构建
	 * 
	 * @return 客户端构建器
	 */
	public static DIClientBuilder builder() {
		return new DIClientBuilder();
	}

	/**
	 * 登录AC
	 * 
	 * @param key    key
	 * @param secret secret
	 * @return AC访问令牌
	 */
	public ACAccessToken login(String key, String secret) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/oauth2/token", this.acUrl);
			break;
		case LOCAL:
			// NOT SUPPORT
			return null;
		}
		JSONObject json = new JSONObject();
		json.put("grant_type", "client_credentials");
		Map<String, String> headers = new HashMap<>();
		headers.put("Authorization", "Basic " + Base64.encodeBase64String((key + ":" + secret).getBytes()));
		String response = HttpClientUtils.post(url, json.toJSONString(), headers);
		return JSONObject.parseObject(response, ACAccessToken.class);
	}

	/**
	 * 重启基站
	 * 
	 * @param gatewayMac 基站MAC地址
	 */
	public void rebootGateway(String gatewayMac) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/cassia/reboot?mac={1}&access_token={2}", acUrl,
					MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			// NOT SUPPORT
			return;
		}
		String response = "";
		try {
			response = HttpClientUtils.post(url, null);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},response={}", gatewayMac, response);
		}
	}

	/**
	 * 查询基站状态
	 * 
	 * @param gatewayMac 基站MAC地址
	 * @return 基站状态
	 */
	public GatewayStatus getGatewayStatus(String gatewayMac) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/cassia/hubs/{1}?access_token={2}", acUrl,
					MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			// NOT SUPPORT
			return null;
		}
		String response = "";
		try {
			response = HttpClientUtils.get(url);
			return GatewayStatus.parseFromJson(response);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},response={}", gatewayMac, response);
		}
		return null;
	}

	/**
	 * 查询所有在线基站
	 * 
	 * @return 在线基站
	 */
	public List<GatewayStatus> getOnlineGateway() {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/cassia/hubs?access_token={1}", acUrl, this.getAccessToken());
			break;
		case LOCAL:
			// NOT SUPPORT
			return null;
		}
		String response = "";
		try {
			response = HttpClientUtils.get(url);
			return JSONObject.parseArray(response, GatewayStatus.class);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("response={}", response);
		}
		return null;
	}

	/**
	 * 查询基站已连接的设备
	 * 
	 * @param gatewayMac 基站MAC地址
	 * @return 基站已连接的设备
	 */
	public DeviceConnectionState getConnectedDeviceList(String gatewayMac) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gap/nodes?connection_state=connected&mac={1}&access_token={2}", acUrl,
					MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gap/nodes?connection_state=connected", this.getGatewayUrl());
			break;
		}
		String response = "";
		try {
			response = HttpClientUtils.get(url);
			if (StringUtils.isEmpty(response)) {
				return null;
			}
			return DeviceConnectionState.parseFromJson(response);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("url={},response={}", url, response);
		}
		return null;
	}

	/**
	 * 跳绳清零
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       跳绳MAC
	 * @return 执行结果
	 */
	public Map<String, Boolean> startRope(String gatewayMac, List<String> macs) {
		Map<String, Boolean> result = new LinkedHashMap<>(macs.size());
		CountDownLatch latch = new CountDownLatch(macs.size());
		macs.forEach(mac -> {
			// 倒计时60秒
			String ropeStartCmd = RopeCmd.generateRopeStartCmd(0, 60, 0);
			threadPool.execute(() -> {
				boolean success = writeToMioRope(gatewayMac, mac, ropeStartCmd);
				result.put(mac, success);
				latch.countDown();
			});
		});
		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn(e.getMessage());
		}
		return result;
	}

	/**
	 * 跳绳清零
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       跳绳MAC
	 * @param handle     写入数据的handle
	 * @return 执行结果
	 */
	public Map<String, Boolean> startRope(String gatewayMac, List<String> macs, int handle) {
		Map<String, Boolean> result = new LinkedHashMap<>(macs.size());
		CountDownLatch latch = new CountDownLatch(macs.size());
		macs.forEach(mac -> {
			// 倒计时60秒
			String ropeStartCmd = RopeCmd.generateRopeStartCmd(0, 60, 0);
			threadPool.execute(() -> {
				// 写入数据的handle
				boolean success = writeHex(gatewayMac, mac, handle, ropeStartCmd);
				result.put(mac, success);
				latch.countDown();
			});
		});
		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn(e.getMessage());
		}
		return result;
	}

	/**
	 * 跳绳OTA
	 * 
	 * @param gatewayMac      网关MAC
	 * @param mac             跳绳MAC
	 * @param firmwareVersion 固件版本
	 * @param filePath        固件文件地址
	 * @return OTA结果
	 */
	public boolean ropeOta(String gatewayMac, String mac, String firmwareVersion, String filePath) {
		String currentFirmwareVersion = this.getMioRopeFirmwareVersion(gatewayMac, mac);
		log.info(mac + "：当前版本：" + currentFirmwareVersion);
		if (StringUtils.equals(firmwareVersion, currentFirmwareVersion)) {
			log.info(mac + "：已是当前版本：" + firmwareVersion + "，不需要升级");
			return true;
		}
		long start = System.currentTimeMillis();
		ZipFile otaFile;
		try {
			otaFile = new ZipFile(new File(filePath));
		} catch (Exception e) {
			return false;
		}
		OtaFileInfo otaFileInfo = RopeCmd.getOtaFileInfo(otaFile);
		IOUtils.closeQuietly(otaFile);
		Integer mainNotifyHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_NOTIFY_CHARACTERISTIC_UUID);
		if (mainNotifyHandle == null) {
			return false;
		}
		boolean openNotify = this.openNotify(gatewayMac, mac, mainNotifyHandle + 1);
		if (!openNotify) {
			return false;
		}
		Integer notifyHandle = null;
		Integer controlHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_CONTROL_WRITE_CHARACTERISTIC_UUID);
		if (controlHandle == null) {
			controlHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_OLD_WRITE_NOTIFY_CHARACTERISTIC_UUID);
			Integer packageHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_OLD_FILE_WRITE_CHARACTERISTIC_UUID);
			notifyHandle = controlHandle;
			// 旧版
			if (controlHandle == null || packageHandle == null) {
				return false;
			}
			boolean success = this.openNotify(gatewayMac, mac, notifyHandle + 1);
			if (!success) {
				return false;
			}
			// 开始OTA
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x01Cmd());
			if (!success) {
				return false;
			}
			sleep(50);

			// 发送 OTA文件大小
			success = this.writeHex(gatewayMac, mac, packageHandle,
					RopeCmd.OldOta.generateOtaFileSizeCmd(otaFileInfo.getFileSize()), true);
			if (!success) {
				return false;
			}
			sleep(50);

			// 开始发送 OTA 头信息（0x02）
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x02Cmd(0));
			if (!success) {
				return false;
			}
			sleep(50);

			// 发送 OTA 头信息
			success = this
					.writeHex(gatewayMac, mac, packageHandle,
							RopeCmd.OldOta.generateOtaHeaderInfoCmd(otaFileInfo.getProjectNumber(),
									otaFileInfo.getApplicationVersion().intValue(), otaFileInfo.getFirmwareCrc16()),
							false);
			if (!success) {
				return false;
			}
			sleep(50);

			// 发送 OTA 头信息结束（0x02）
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x02Cmd(1));
			if (!success) {
				return false;
			}
			sleep(50);

			// 使设备进入 OTA 文件接收模式（0x03）
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x03Cmd());
			if (!success) {
				return false;
			}
			sleep(50);
			int sended = 0;
			// 开始传输OTA文件
			try {
				int available = 0;
				while ((available = otaFileInfo.getBinFileInputStream().available()) > 0) {
					byte[] buf = new byte[Math.min(20, available)];
					otaFileInfo.getBinFileInputStream().read(buf);
					int retry = 2;
					while (!(success = this.writeHex(gatewayMac, mac, packageHandle, HexUtils.toHex(buf), true))
							&& retry > 0) {
						retry--;
						sleep(5000);
					}
					if (!success) {
						log.warn(mac + ":升级失败");
						return false;
					}
					sended += buf.length;
					log.debug(mac + ":进度：" + sended + "/" + otaFileInfo.getFileSize());
					if (sended % 1000 == 0) {
						log.info(mac + ":进度：" + sended + "/" + otaFileInfo.getFileSize());
					}
				}
			} catch (IOException e) {
				return false;
			}
			sleep(50);

			// 使设备自校验 OTA 文件的有效性（0x04）
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x04Cmd());
			if (!success) {
				return false;
			}
			sleep(50);

			// 使设备激活 OTA 文件并复位（0x05）
			success = this.writeHex(gatewayMac, mac, controlHandle, RopeCmd.OldOta.generate0x05Cmd());
			if (!success) {
				return false;
			}
			sleep(50);
			log.info(mac + ":升级完成，耗时：" + (System.currentTimeMillis() - start) + "ms");
			return true;
		} else {
			// 新版
			notifyHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_CONTROL_NOTIFY_CHARACTERISTIC_UUID);
			if (controlHandle == null || notifyHandle == null) {
				return false;
			}
			this.openNotify(gatewayMac, mac, notifyHandle + 1);
			String cmd = RopeCmd.generateOtaInfoCmd(otaFile, 0, 0);
			List<String> splitCmd = RopeCmd.splitCmd(HexUtils.toByteArray(cmd));
			for (String hex : splitCmd) {
				boolean success = this.writeHex(gatewayMac, mac, controlHandle, hex);
				if (!success) {
					return false;
				}
			}
			return true;
		}

	}

	/**
	 * 通过基站下发十六进制数据给已连接的蓝牙设备
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean writeHex(String gatewayMac, String mac, int handle, String hex) {
		return writeHex(gatewayMac, mac, handle, hex, false);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的蓝牙设备
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @param hex        要下发的十六进制数据
	 * @param noResponse 不需要设备响应
	 * @return 写入结果
	 */
	public boolean writeHex(String gatewayMac, String mac, int handle, String hex, boolean noResponse) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format(
					"{0}/api/gatt/nodes/{1}/handle/{2}/value/{3}?mac={4}&access_token={5}&noresponse={6}", acUrl,
					MacUtils.convertMac(mac), handle, hex, MacUtils.convertMac(gatewayMac), this.getAccessToken(),
					noResponse ? 1 : 0);
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gatt/nodes/{1}/handle/{2}/value/{3}?noresponse={4}", this.gatewayUrl,
					MacUtils.convertMac(mac), handle, hex, noResponse ? 1 : 0);
			break;
		}
		String response = "";
		try {
			response = HttpClientUtils.get(url);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},mac={},hex={},handle={},response={}", gatewayMac, mac, hex, handle, response);
		}
		return noResponse ? "".equals(response) || isSuccess(response) : isSuccess(response);
	}

	/**
	 * 通过基站读取已连接的蓝牙设备对应handle的数据
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     要读取数据的handle，与UUID关联
	 * @return 读取到的数据
	 */
	public String readValue(String gatewayMac, String mac, int handle) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gatt/nodes/{1}/handle/{2}/value?mac={3}&access_token={4}", this.acUrl,
					MacUtils.convertMac(mac), handle, MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gatt/nodes/{1}/handle/{2}/value", this.gatewayUrl, MacUtils.convertMac(mac),
					handle);
			break;
		}
		return this.readValue(url);
	}

	/**
	 * 获取跳绳固件版本
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        跳绳MAC
	 * @return 跳绳固件版本
	 */
	public String getMioRopeFirmwareVersion(String gatewayMac, String mac) {
		Integer firmwareHandle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_FIRMWARE_CHARACTERISTIC_UUID);
		if (firmwareHandle == null) {
			return null;
		}
		String firmwareVersion = this.readValue(gatewayMac, mac, firmwareHandle);
		return StringUtils.isEmpty(firmwareVersion) ? null : HexUtils.decodeHexStr(firmwareVersion);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的MioPod心率带-GET
	 * 
	 * @param gatewayMac 基站MAC
	 * @param miopodMac  蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean getWriteToMioPod(String gatewayMac, String miopodMac, String hex) {
		return writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, hex);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的MioPod心率带-PUSH
	 * 
	 * @param gatewayMac 基站MAC
	 * @param miopodMac  蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean pushWriteToMioPod(String gatewayMac, String miopodMac, String hex) {
		return writeHex(gatewayMac, miopodMac, MioPODCmd.PUSH_WRITE_HANDLE, hex);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的MioPod心率带-POST
	 * 
	 * @param gatewayMac 基站MAC
	 * @param miopodMac  蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean postWriteToMioPod(String gatewayMac, String miopodMac, String hex) {
		return writeHex(gatewayMac, miopodMac, MioPODCmd.POST_WRITE_HANDLE, hex);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的MioBand手环
	 * 
	 * @param gatewayMac 基站MAC
	 * @param miobandMac 蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean writeToMioBand(String gatewayMac, String miobandMac, String hex) {
		return writeHex(gatewayMac, miobandMac, MioBandCmd.WRITE_HANDLE, hex);
	}

	/**
	 * 通过基站下发十六进制数据给已连接的跳绳
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return 写入结果
	 */
	public boolean writeToMioRope(String gatewayMac, String mac, String hex) {
		Integer handle = this.getHandle(gatewayMac, mac, RopeCmd.ROPE_WRITE_CHARACTERISTIC_UUID);
		if (handle == null) {
			log.warn("读取跳绳特征值失败：网关:{}，跳绳：{}", gatewayMac, mac);
			return false;
		}
		return writeHex(gatewayMac, mac, handle, hex);
	}

	/**
	 * 通过基站下发数据给已连接的MioBand手环
	 * 
	 * @param gatewayMac         基站MAC
	 * @param miobandMac         蓝牙设备MAC
	 * @param transportLayerData 要下发的数据
	 * @param mtu                MTU
	 * @return 写入结果
	 */
	public boolean writeToMioBand(String gatewayMac, String miobandMac, TransportLayerData transportLayerData,
			int mtu) {
		List<LinkLayerData> linkLayerDataList = transportLayerData.toLinkLayerData(mtu);
		for (LinkLayerData linkLayerData : linkLayerDataList) {
			boolean success = this.writeToMioBand(gatewayMac, miobandMac, linkLayerData.toHex());
			if (!success) {
				return false;
			}
		}
		return true;
	}

	/**
	 * 查询蓝牙设备对应特征的handle
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param uuid       特征UUID
	 * @return handle
	 */
	public Integer getHandle(String gatewayMac, String mac, String uuid) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gatt/nodes/{1}/characteristics?mac={2}&access_token={3}&uuid={4}",
					acUrl, MacUtils.convertMac(mac), MacUtils.convertMac(gatewayMac), this.getAccessToken(), uuid);
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gatt/nodes/{1}/characteristics?mac={2}&uuid={3}", this.gatewayUrl,
					MacUtils.convertMac(mac), uuid);
			break;
		}
		return this.getHandle(url, uuid);
	}

	/**
	 * 打开已连接的蓝牙设备数据通知
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @return 是否成功
	 */
	public boolean openNotify(String gatewayMac, String mac, int handle) {
		return writeHex(gatewayMac, mac, handle, OPEN_NOTIFY_VALUE);
	}

	/**
	 * 打开已连接的蓝牙设备数据通知(需ACK)
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @return 是否成功
	 */
	public boolean openIndication(String gatewayMac, String mac, int handle) {
		return writeHex(gatewayMac, mac, handle, OPEN_INDICATION_VALUE);
	}

	/**
	 * 关闭已连接的蓝牙设备数据通知
	 * 
	 * @param gatewayMac 基站MAC
	 * @param mac        蓝牙设备MAC
	 * @param handle     写入数据的handle，与UUID关联
	 * @return 是否成功
	 */
	public boolean closeNotify(String gatewayMac, String mac, int handle) {
		return writeHex(gatewayMac, mac, handle, CLOSE_NOTIFY_VALUE);
	}

	/**
	 * 连接蓝牙设备
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       蓝牙设备MAC
	 * @param options    选项
	 * @return 连接结果
	 */
	public Map<String, Boolean> connectBleDevice(String gatewayMac, List<String> macs, Map<String, Object> options) {
		Map<String, Boolean> result = new LinkedHashMap<>(macs.size());
		macs.forEach(mac -> {
			result.put(mac, connectBleDevice(gatewayMac, mac, options));
		});
		return result;
	}

	/**
	 * 连接mioPOD心率带
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        miopOD MAC
	 * @return 是否连接成功
	 */
	public boolean connectMioPOD(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "random");
		return connectBleDevice(gatewayMac, mac, options);
	}

	/**
	 * 连接Mio Band手环
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        Mio Band手环MAC
	 * @return 是否连接成功
	 */
	public boolean connectMioBand(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "random");
		return connectBleDevice(gatewayMac, mac, options);
	}

	/**
	 * 连接Mio跳绳
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        Mio跳绳MAC
	 * @return 是否连接成功
	 */
	public boolean connectMioRope(String gatewayMac, String mac) {
		Map<String, Object> options = new HashMap<>();
		options.put("type", "public");
		return connectBleDevice(gatewayMac, mac, options);
	}

	/**
	 * 连接蓝牙设备
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        蓝牙设备MAC
	 * @param options    选项
	 * @return 是否连接成功
	 */
	public boolean connectBleDevice(String gatewayMac, String mac, Map<String, Object> options) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gap/nodes/{1}/connection?mac={2}&access_token={3}", acUrl,
					MacUtils.convertMac(mac), MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gap/nodes/{1}/connection", this.gatewayUrl, MacUtils.convertMac(mac));
			break;
		}
		String response = "";
		try {
			response = HttpClientUtils.post(url, JSONObject.toJSONString(options));
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},mac={},response={}", gatewayMac, mac, response);
		}
		return isSuccess(response);
	}

	/**
	 * 断开蓝牙设备连接
	 * 
	 * @param gatewayMac 网关MAC
	 * @param mac        蓝牙设备MAC
	 * @return 是否断开连接成功
	 */
	public boolean disconnectBleDevice(String gatewayMac, String mac) {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gap/nodes/{1}/connection?mac={2}&access_token={3}", acUrl,
					MacUtils.convertMac(mac), MacUtils.convertMac(gatewayMac), this.getAccessToken());
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gap/nodes/{1}/connection", this.gatewayUrl, MacUtils.convertMac(mac));
			break;
		}
		String response = "";
		try {
			response = HttpClientUtils.delete(url);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},mac={},response={}", gatewayMac, mac, response);
		}
		return isSuccess(response);
	}

	/**
	 * 批量连接mioPOD心率带
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       蓝牙设备MAC
	 * @return 是否连接成功
	 */
	public boolean connectMioPODBatch(String gatewayMac, List<String> macs) {
		return connectBleDeviceBatch(gatewayMac, "random", macs);
	}

	/**
	 * 批量连接Mio Band手环
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       蓝牙设备MAC
	 * @return 是否连接成功
	 */
	public boolean connectMioBandBatch(String gatewayMac, List<String> macs) {
		return connectBleDeviceBatch(gatewayMac, "random", macs);
	}

	/**
	 * 批量连接跳绳
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macs       蓝牙设备MAC
	 * @return 是否连接成功
	 */
	public boolean connectRopeBatch(String gatewayMac, List<String> macs) {
		return connectBleDeviceBatch(gatewayMac, "public", macs);
	}

	/**
	 * 批量连接蓝牙设备-指定网关
	 * 
	 * @param gatewayMac 网关MAC
	 * @param macType    mac类型：public/random
	 * @param macs       蓝牙设备MAC
	 * @return 是否连接成功
	 */
	public boolean connectBleDeviceBatch(String gatewayMac, String macType, List<String> macs) {
		JSONObject json = new JSONObject();
		JSONArray msgJsonArray = new JSONArray();
		json.put("list", msgJsonArray);
		json.put("timeout", 30000);
//		json.put("per_dev_timeout", 900000);
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/gap/batch-connect?access_token={1}&mac={2}", this.acUrl,
					this.getAccessToken(), MacUtils.convertMac(gatewayMac));
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gap/batch-connect", this.gatewayUrl);
			break;
		}
		macs.forEach(mac -> {
			JSONObject msgJson = new JSONObject();
			msgJson.put("type", macType);
			msgJson.put("addr", MacUtils.convertMac(mac));
			msgJsonArray.add(msgJson);
		});
		String response = "";
		String params = "";
		try {
			params = json.toJSONString();
			response = HttpClientUtils.post(url, params);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMac={},params={},response={}", gatewayMac, params, response);
		}
		return isSuccess(response);
	}

	/**
	 * 开启基站扫描
	 * 
	 * @param params 扫描参数
	 * @return 是否开启扫描成功
	 */
	public boolean openScan(OpenScanParams params) {
		String url = MessageFormat.format("{0}/api/aps/scan/open?access_token={1}", acUrl, this.getAccessToken());
		String response = "";
		try {
			response = HttpClientUtils.post(url, JSONObject.toJSONString(params));
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("response={}", response);
		}
		return isSuccess(response);
	}

	/**
	 * 关闭基站扫描
	 * 
	 * @param gatewayMacList
	 * @return 是否关闭扫描成功
	 */
	public boolean closeScan(List<String> gatewayMacList) {
		String url = MessageFormat.format("{0}/api/aps/scan/close?access_token={1}", acUrl, this.getAccessToken());
		String response = "";
		try {
			JSONObject jsonObject = new JSONObject();
			jsonObject.put("aps", gatewayMacList);
			response = HttpClientUtils.post(url, jsonObject.toJSONString());
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("gatewayMacList={},response={}", gatewayMacList, response);
		}
		return isSuccess(response);
	}

	/**
	 * 创建SSE客户端接收蓝牙设备通知数据的URL
	 * 
	 * @return 创建SSE客户端接收蓝牙设备通知数据的URL
	 */
	public String getNotifyUrl() {
		String url = "";
		switch (this.type) {
		case AC:
			url = MessageFormat.format("{0}/api/aps/events?access_token={1}", this.acUrl, this.getAccessToken());
			break;
		case LOCAL:
			url = MessageFormat.format("{0}/gatt/nodes?event=1", this.gatewayUrl);
			break;
		}
		return url;
	}

	/**
	 * 创建SSE客户端接收蓝牙设备连接事件的URL
	 * 
	 * @return 创建SSE客户端接收蓝牙设备连接事件的URL
	 */
	public String getConnectionStatusNotifyUrl() {
		String url = "";
		switch (this.type) {
		case AC:
			return this.getNotifyUrl();
		case LOCAL:
			url = MessageFormat.format("{0}/management/nodes/connection-state", this.gatewayUrl);
			break;
		}
		return url;
	}

	/**
	 * 线程休眠
	 * 
	 * @param millis 休眠时间，单位：毫秒
	 */
	protected void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new RuntimeException(e);
		}

	}

	/**
	 * 响应是否成功
	 * 
	 * @param response 响应
	 * @return 响应是否成功
	 */
	protected boolean isSuccess(String response) {
		if (StringUtils.isEmpty(response)) {
			return false;
		}
		if ("success".equalsIgnoreCase(response) || "ok".equalsIgnoreCase(response)) {
			return true;
		}
		JSONValidator jsonValidator = JSONValidator.from(response);
		Type type = jsonValidator.getType();
		if (type == Type.Object) {
			JSONObject jsonObject = JSONObject.parseObject(response);
			if (jsonObject.containsKey("status")) {
				String status = jsonObject.getString("status");
				return "success".equalsIgnoreCase(status) || "ok".equalsIgnoreCase(status)
						|| "accepted".equalsIgnoreCase(status);
			}
		}
		return false;
	}

	/**
	 * 查询蓝牙设备对应特征的handle
	 * 
	 * @param url  URL
	 * @param uuid 特征UUID
	 * @return handle
	 */
	protected Integer getHandle(String url, String uuid) {
		String response = "";
		try {
			response = HttpClientUtils.get(url);
			if (StringUtils.isEmpty(response)) {
				return null;
			}
			JSONValidator jsonValidator = JSONValidator.from(response);
			Type type = jsonValidator.getType();
			if (type == Type.Object) {
				JSONObject jsonObject = JSONObject.parseObject(response);
				if (jsonObject.containsKey("handle")) {
					Integer handle = jsonObject.getInteger("handle");
					return handle;
				}
			} else if (type == Type.Array) {
				JSONArray jsonArray = JSONArray.parseArray(response);
				for (Object obj : jsonArray) {
					JSONObject jsonObj = (JSONObject) obj;
					if (uuid.equals(jsonObj.getString("uuid"))) {
						return jsonObj.getInteger("handle");
					}
				}
			}
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("url:{},uuid:{},response:{}", url, uuid, response);
		}
		return null;
	}

	/**
	 * 通过基站读取已连接的蓝牙设备对应handle的数据
	 * 
	 * @param url URL
	 * @return 数据
	 */
	protected String readValue(String url) {
		String response = "";
		try {
			response = HttpClientUtils.get(url);
		} catch (Exception e) {
			response = e.getMessage();
		} finally {
			log.debug("URL:{},response:{}", url, response);
		}
		if (StringUtils.isEmpty(response)) {
			return null;
		}
		JSONValidator jsonValidator = JSONValidator.from(response);
		Type type = jsonValidator.getType();
		if (type == Type.Object) {
			JSONObject jsonObject = JSONObject.parseObject(response);
			if (jsonObject.containsKey("value")) {
				return jsonObject.getString("value");
			} else {
				return null;
			}
		} else if (type == Type.Value) {
			return response;
		} else {
			return null;
		}
	}
}
