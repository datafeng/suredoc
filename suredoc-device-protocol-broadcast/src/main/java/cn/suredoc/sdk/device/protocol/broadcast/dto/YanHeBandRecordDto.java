package cn.suredoc.sdk.device.protocol.broadcast.dto;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * 研和手表广播数据
 */
@Setter
@Getter
public class YanHeBandRecordDto implements Serializable {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	/**
	 * 设备mac
	 */
	private String mac;
	/**
	 * 设备UUID
	 */
	private String uuid;
	
}
