package cn.suredoc.sdk.device.protocol.broadcast.dto;

import java.util.Date;

import lombok.Getter;
import lombok.Setter;

/**
 * 跳绳广播数据详情
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class RopeRecordDetailDto extends RopeRecordDto {
	private static final long serialVersionUID = 8898125480140675631L;
	/**
	 * 数据时间戳
	 */
	private Date time;
	/**
	 * 信号强度
	 */
	private Integer rssi;

}
