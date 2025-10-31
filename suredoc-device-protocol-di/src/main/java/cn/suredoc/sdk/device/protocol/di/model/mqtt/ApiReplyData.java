package cn.suredoc.sdk.device.protocol.di.model.mqtt;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * API响应数据
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class ApiReplyData implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 响应码
	 */
	private Integer code;
	/**
	 * 响应数据
	 */
	private ApiReplyBody body;

	@Setter
	@Getter
	public static class ApiReplyBody implements Serializable {
		private static final long serialVersionUID = 6350877369065125086L;
		/**
		 * Service UUID
		 */
		private String service;
		/**
		 * Characteristic UUID
		 */
		private String characteristic;
		/**
		 * 设备数据，十六进制
		 */
		private String value;
		/**
		 * 响应结果
		 */
		private String result;
	}
}
