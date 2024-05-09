package cn.suredoc.sdk.device.protocol.di.event;

import java.io.Serializable;

import com.alibaba.fastjson.JSONObject;

import lombok.Getter;
import lombok.Setter;

/**
 * 基站状态变更事件
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class GatewayStateEvent implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 基站MAC
	 */
	private String gatewayMac;
	/**
	 * 基站型号
	 */
	private String model;
	/**
	 * 时间戳（毫秒级）
	 */
	private long timestamp;
	/**
	 * 在线状态
	 */
	private State state;
	/**
	 * 网关来源
	 */
	private GatewaySource source;

	/**
	 * 在线状态
	 * 
	 * @author grit
	 *
	 */
	public enum State {
		ONLINE, OFFLINE;
	}

	/**
	 * 网关来源
	 * 
	 * @author grit
	 *
	 */
	public enum GatewaySource {
		AC, MQTT;
	}

	public static GatewayStateEvent parseFromJson(String json) {
		return JSONObject.parseObject(json, GatewayStateEvent.class);
	}
}
