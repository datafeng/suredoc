package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.RequestOrAckData;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class MioPODRequestOrAckEvent implements Serializable {

	private static final long serialVersionUID = 1L;
	/**
	 * 上传数据的基站MAC地址
	 */
	private String gatewayMac;
	/**
	 * mioPOD MAC地址
	 */
	private String mac;
	/**
	 * 数据
	 */
	private RequestOrAckData data;
	/**
	 * 收到数据的时间：毫秒时间戳
	 */
	private long time;
}
