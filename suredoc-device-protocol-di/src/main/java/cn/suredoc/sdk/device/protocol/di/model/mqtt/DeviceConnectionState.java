package cn.suredoc.sdk.device.protocol.di.model.mqtt;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class DeviceConnectionState implements Serializable {
	private static final long serialVersionUID = 9157690580601707127L;
	/**
	 * 设备MAC
	 */
	private String handle;
	/**
	 * connected: BLE连接完成事件, disconnected: BLE连接断开事件
	 */
	private String connectionState;
	/**
	 * 网关芯片ID
	 */
	private Integer chipId;
	/**
	 * 断开原因
	 */
	private String reason;

}
