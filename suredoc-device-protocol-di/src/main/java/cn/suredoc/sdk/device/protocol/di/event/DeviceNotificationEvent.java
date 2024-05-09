package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * AC通知数据
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class DeviceNotificationEvent implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 收到数据的特征值
	 */
	private int handle;
	/**
	 * 基站MAC
	 */
	private String gatewayMac;
	/**
	 * 蓝牙设备MAC
	 */
	private String mac;
	/**
	 * 设备数据
	 */
	private String value;
	/**
	 * 收到数据的时间戳（毫秒级）
	 */
	private long timestamp;
}
