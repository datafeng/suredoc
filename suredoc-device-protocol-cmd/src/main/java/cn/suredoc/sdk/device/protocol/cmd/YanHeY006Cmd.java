package cn.suredoc.sdk.device.protocol.cmd;

import lombok.extern.slf4j.Slf4j;

/**
 * 研和Y006手表指令
 * 
 * @author grit
 *
 */
@Slf4j
public class YanHeY006Cmd {
	/**
	 * 主服务UUID
	 */
	public static final String MAIN_SERVICE_UUID = "0000fe51-0000-1000-8000-00805f9b34fb";

	/**
	 * 写入数据主通道：write without response
	 */
	public static final String MAIN_WRITE_CHARACTERISTIC_UUID = "00000001-0000-1001-8001-00805f9b07d0";
	/**
	 * 数据通知通道：notify
	 */
	public static final String MAIN_NOTIFY_CHARACTERISTIC_UUID = "00000002-0000-1001-8001-00805f9b07d0";
	/**
	 * 数据通知通道：notify
	 */
	public static final String MAIN_NOTIFY_CHARACTERISTIC_UUID_SHORT = "0002";
	/**
	 * 大数据写入数据主通道：write without response
	 */
	public static final String BIG_DATA_WRITE_CHARACTERISTIC_UUID = "00000003-0000-1001-8001-00805f9b07d0";
	/**
	 * 大数据通知通道：notify
	 */
	public static final String BIG_DATA_NOTIFY_CHARACTERISTIC_UUID = "00000004-0000-1001-8001-00805f9b07d0";
	/**
	 * 大数据通知通道：notify
	 */
	public static final String BIG_DATA_NOTIFY_CHARACTERISTIC_UUID_SHORT = "0004";
}
