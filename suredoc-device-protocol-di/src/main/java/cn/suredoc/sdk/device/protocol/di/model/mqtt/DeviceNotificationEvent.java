package cn.suredoc.sdk.device.protocol.di.model.mqtt;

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
	 * 蓝牙设备MAC
	 */
	private String id;
	/**
	 * Service UUID
	 */
	private String service;
	/**
	 * Characteristic UUID
	 */
	private String characteristic;
	/**
	 * 数据类型 notification, indication
	 */
	private String dataType;
	/**
	 * 设备数据
	 */
	private String value;
}
