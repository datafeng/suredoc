package cn.suredoc.sdk.device.protocol.broadcast.dto;

import java.util.Date;

import lombok.Getter;
import lombok.Setter;

/**
 * 心率广播数据
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class HrRecordDetailDto extends HrRecordDto {
	private static final long serialVersionUID = -4829419146555926352L;
	/**
	 * 数据时间戳
	 */
	private Date time;
	/**
	 * 信号强度
	 */
	private Integer rssi;

}
