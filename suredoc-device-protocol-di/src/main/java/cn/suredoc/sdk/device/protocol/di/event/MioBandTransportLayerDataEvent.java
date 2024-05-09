package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.TransportLayerData;
import lombok.Getter;
import lombok.Setter;

/**
 * Mio Band手环传输层数据
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class MioBandTransportLayerDataEvent implements Serializable {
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
	 * 传输层数据
	 */
	private TransportLayerData transportLayerData;
	/**
	 * 收到数据的时间戳（毫秒级）
	 */
	private long timestamp;
}
