package cn.suredoc.sdk.device.protocol.broadcast.dto;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * 体育课实时心率数据
 */
@Setter
@Getter
public class HrRecordDto implements Serializable {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	/**
	 * 设备mac
	 */
	private String mac;
	/**
	 * 心率
	 */
	private int hr;
	/**
	 * 最大心率
	 */
	private Integer hrMax;
	/**
	 * 卡路里（千卡）
	 */
	private Integer calorie;
	/**
	 * 有效运动时间(秒)
	 */
	private Integer seconds;

}
