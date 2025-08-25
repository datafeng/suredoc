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
	 * 最大心率，仅Mio Band有
	 */
	private Integer hrMax;
	/**
	 * 卡路里（千卡），仅Mio Band有
	 */
	private Integer calorie;
	/**
	 * 有效运动时间(秒)，仅Mio Band有
	 */
	private Integer seconds;
	/**
	 * 步数，仅HW805有
	 */
	private Integer steps;
	/**
	 * 节奏，仅HW805有
	 */
	private Integer cadence;
	/**
	 * 电量，仅HW805有
	 */
	private Integer battery;

}
