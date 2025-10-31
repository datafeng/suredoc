package cn.suredoc.sdk.device.protocol.di.model.mqtt;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * API请求数据
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class ApiActionData implements Serializable {
	private static final long serialVersionUID = 6350877369065125086L;
	/**
	 * 请求的URL
	 */
	private String url;
	/**
	 * 请求方法
	 */
	private String method;
	/**
	 * 请求数据
	 */
	private Object body;

}
