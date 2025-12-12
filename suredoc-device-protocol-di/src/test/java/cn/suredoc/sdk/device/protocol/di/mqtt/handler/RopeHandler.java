package cn.suredoc.sdk.device.protocol.di.mqtt.handler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd.RopeLinkLayerData;
import cn.suredoc.sdk.device.protocol.di.mqtt.BaseMqttTest;
import cn.suredoc.sdk.device.protocol.dto.rope.RopeCmdData;
import cn.suredoc.sdk.device.protocol.dto.rope.RopeCmdData0x80;
import lombok.extern.slf4j.Slf4j;

/**
 * Mio跳绳数据处理
 * 
 * @author grit
 *
 */
@Slf4j
public class RopeHandler extends BaseMqttTest {

	// TODO cache
	private static final Map<String, List<RopeLinkLayerData>> layerDataMap = Collections
			.synchronizedMap(new LinkedHashMap<>());
	// TODO cache
	private static final Map<String, Integer> mtuMap = Collections.synchronizedMap(new LinkedHashMap<>());

	private int getMtu(String mac) {
		Integer mtu = mtuMap.get(mac);
		return mtu == null ? 23 : mtu.intValue();
	}
	public RopeHandler() {
		super.startMqtt(null);
	}
	/**
	 * 处理连接事件
	 * 
	 * @param gatewayMac
	 * @param mac
	 */
	public void onConnected(String gatewayMac, String mac) {
		// 打开通知
		openIndication(gatewayMac, mac, RopeCmd.ROPE_MAIN_SERVICE_UUID, RopeCmd.ROPE_INDICATION_CHARACTERISTIC_UUID);
	}

	/**
	 * 处理跳绳通知数据
	 * 
	 * @param gatewayMac
	 * @param ropeMac
	 * @param value
	 */
	public void handleRopeNotifyData(String gatewayMac, String ropeMac, String value) {
		RopeLinkLayerData linkLayerData = RopeLinkLayerData.parseFromHex(value);
		if (linkLayerData == null) {
			return;
		}
		this.handleLinkLayerData(gatewayMac, ropeMac, linkLayerData);
	}

	/**
	 * 处理链路层数据
	 * 
	 * @param gatewayMac
	 * @param ropeMac
	 * @param data
	 */
	public void handleLinkLayerData(String gatewayMac, String ropeMac, RopeLinkLayerData data) {
		log.info("LinkLayerData:" + JsonUtils.toJson(data));
		List<RopeLinkLayerData> list = null;
		if (data.getSeq() == null) {
			list = new ArrayList<>();
		} else {
			list = getLinkLayerData(ropeMac);
			log.info("cached list:" + JsonUtils.toJson(list));
			if (CollectionUtils.isEmpty(list)) {
				// 丢包，异常终止
				log.warn("丢包");
				return;
			}
			RopeLinkLayerData latest = list.get(list.size() - 1);
			if (latest.getSeq() != null && latest.getSeq() != data.getSeq() - 1) {
				// 丢包，异常终止
				log.warn("丢包");
				return;
			}

		}
		list.add(data);
		RopeLinkLayerData firstData = list.get(0);
		long receivedLength = list.stream().collect(Collectors.summarizingInt(o -> o.getPayload().length)).getSum();
		log.info("receivedLength:{}", receivedLength);
		if (receivedLength > firstData.getLength().intValue()) {
			clearLinkLayerData(ropeMac);
			log.warn("数据异常");
			return;
		}
		// 数据接收完成
		if (receivedLength == firstData.getLength().intValue()) {
			clearLinkLayerData(ropeMac);
			RopeCmdData transportLayerData = RopeCmdData.parseFromLinkLayerData(list);
			handleTransportLayerData(gatewayMac, ropeMac, transportLayerData);
			return;
		}
		layerDataMap.put(ropeMac, list);
	}

	/**
	 * 处理传输层数据
	 * 
	 * @param gatewayMac
	 * @param ropeMac
	 * @param transportLayerData
	 */
	public void handleTransportLayerData(String gatewayMac, String ropeMac, RopeCmdData transportLayerData) {
		// TODO
		log.info("传输层数据：跳绳：{}，结果：{}", ropeMac, JsonUtils.toJson(transportLayerData));
		String response = transportLayerData.success();
		if (!StringUtils.isEmpty(response)) {
			this.writeToMioRope(gatewayMac, ropeMac, response);
		}
	}

	protected static void sleep() {
		try {
			Thread.sleep(500);
		} catch (InterruptedException e) {
			log.warn(e.getMessage());
		}
	}

	/**
	 * 通过基站下发十六进制数据给已连接的跳绳
	 * 
	 * @param gatewayMac 基站MAC
	 * @param ropeMac    蓝牙设备MAC
	 * @param hex        要下发的十六进制数据
	 * @return
	 */
	public boolean writeToMioRope(String gatewayMac, String ropeMac, String hex) {
		return writeHex(gatewayMac, ropeMac, RopeCmd.ROPE_MAIN_SERVICE_UUID, RopeCmd.ROPE_WRITE_CHARACTERISTIC_UUID,
				hex, false);
	}

	/**
	 * 拉取数据
	 * 
	 * @param gatewayMac
	 * @param ropeMac
	 * @param seq
	 * @param mtu
	 */
	public void pullData(String gatewayMac, String ropeMac, int seq, int mtu) {
		// 同步时间
		RopeCmdData0x80 cmd0x80 = new RopeCmdData0x80();
		cmd0x80.setTime(System.currentTimeMillis() / 1000);
		boolean success = writeToMioRope(gatewayMac, ropeMac, cmd0x80.toHex());
		log.info("同步时间：跳绳：{}，结果：{}", ropeMac, success);
//		sleep();

	}

	/**
	 * 拉取数据
	 * 
	 * @param gatewayMac
	 * @param ropeMac
	 */
	public void pullData(String gatewayMac, String ropeMac) {
		int seq = 0;
		int mtu = getMtu(ropeMac);
		this.pullData(gatewayMac, ropeMac, seq, mtu);
	}

	/**
	 * 缓存的链路层数据
	 * 
	 * @param mac
	 */
	public List<RopeLinkLayerData> getLinkLayerData(String mac) {
		return layerDataMap.get(mac);
	}

	/**
	 * 清除缓存的链路层数据
	 * 
	 * @param mac
	 */
	private void clearLinkLayerData(String mac) {
		layerDataMap.remove(mac);
	}

}
