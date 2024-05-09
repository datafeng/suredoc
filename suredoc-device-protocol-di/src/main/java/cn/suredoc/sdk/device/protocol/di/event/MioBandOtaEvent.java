package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.OtaCmdData.OtaCmdResponse;
import lombok.Getter;
import lombok.Setter;

/**
 * Mio Band手环OTA指令响应事件
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class MioBandOtaEvent implements Serializable {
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
	 * OTA指令响应数据
	 */
	private OtaCmdResponse response;
	/**
	 * OTA指令响应数据JSON
	 */
	private String responseJson;
	/**
	 * 收到数据的时间戳（毫秒级）
	 */
	private long timestamp;
}
