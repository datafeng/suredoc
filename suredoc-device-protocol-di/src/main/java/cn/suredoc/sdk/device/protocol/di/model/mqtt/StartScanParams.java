package cn.suredoc.sdk.device.protocol.di.model.mqtt;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class StartScanParams implements Serializable {
	private static final long serialVersionUID = -2481440530063749916L;
	private ScanParams start;
	private NotificationParams notification;

	@Setter
	@Getter
	public static class ScanParams {
		/**
		 * 开关配置 空字符串: 关闭, active: Active扫描方式（常用方式）, passive: Passive扫描方式
		 */
		private String use = "active";
		/**
		 * (Optional): BLE设备广播名称过滤，支持通配符
		 */
		private String filter_name = "mioPOD*,Mio*,JC-*";
		/**
		 * (Optional): filter for device MAC
		 */
		private String filter_mac;
		/**
		 * (Optional): BLE设备MAC过滤，支持通配符
		 */
		private String filter_uuid;
		/**
		 * (Optional): 上报BLE广播包是否携带timestamp字段
		 */
		private String timestamp = "1";
		/**
		 * (Optional): BLE设备广播RSSI值过滤
		 */
		private Integer filter_rssi;
		/**
		 * (Optional): BLE设备广播包滤重开关、周期，建议配置为10000（表示10秒）
		 */
		private Integer filter_duplicates = 10000;
	}

	@Setter
	@Getter
	public static class NotificationParams {
		/**
		 * 开关配置 空字符串: 关闭, uuid: 数据上报携带uuid方式, handle: 数据上报handle方式
		 */
		private String use = "uuid";
	}

}
