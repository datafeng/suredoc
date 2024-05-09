package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import lombok.Getter;
import lombok.Setter;

/**
 * 连接状态变更事件
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class DeviceConnectionStateEvent implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 基站MAC
	 */
	private String gatewayMac;
	/**
	 * 蓝牙设备MAC
	 */
	private String mac;
	/**
	 * 时间戳（毫秒级）
	 */
	private long timestamp;

	private ConnectionState state;

	/**
	 * 连接状态
	 * 
	 * @author grit
	 *
	 */
	public enum ConnectionState {
		CONNECTED, DISCONNECTED;
	}
	
	public static DeviceConnectionStateEvent parseFromJson(String json) {
		return JsonUtils.toBean(json, DeviceConnectionStateEvent.class);
	}
}
