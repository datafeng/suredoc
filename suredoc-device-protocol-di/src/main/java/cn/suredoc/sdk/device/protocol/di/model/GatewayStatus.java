package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;

import com.alibaba.fastjson.JSONObject;

import lombok.Getter;
import lombok.Setter;

/**
 * 基站状态
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class GatewayStatus implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 基站MAC
	 */
	private String mac;
	/**
	 * 基站型号
	 */
	private String model;
	/**
	 * 时间戳（毫秒级）
	 */
	private long time;
	/**
	 * 在线状态:online/offline
	 */
	private String status;
	/**
	 * 固件版本
	 */
	private String version;
	/**
	 * 正在更新的固件版本
	 */
	private String update_version;
	/**
	 * 固件更新状态，例：update_ok
	 */
	private String update_status;
	/**
	 * 更新进度
	 */
	private Integer update_progress;

	public static GatewayStatus parseFromJson(String json) {
		return JSONObject.parseObject(json, GatewayStatus.class);
	}
}
