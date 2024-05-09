package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class MioPODMessageEvent implements Serializable {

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
	 * protobuf数据
	 */
	private byte[] data;
	/**
	 * mioPOD指令
	 */
	private int miopodCmd;
	/**
	 * 会话ID
	 */
	private int sid;
	/**
	 * 收到数据的时间：毫秒时间戳
	 */
	private long time;
}
