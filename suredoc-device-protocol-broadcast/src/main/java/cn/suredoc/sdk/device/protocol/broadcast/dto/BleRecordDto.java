package cn.suredoc.sdk.device.protocol.broadcast.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * 基站广播实时数据
 */
@Setter
@Getter
public class BleRecordDto implements Serializable {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Mio手环心率数据列表
	 */
	private List<HrRecordDetailDto> hrList;
	/**
	 * 心率带数据列表
	 */
	private List<HrRecordDetailDto> miopodHrList;
	/**
	 * 跳绳数据列表
	 */
	private List<RopeRecordDetailDto> ropeList;
	/**
	 * 上传时间
	 */
	private Date uploadTime;
	/**
	 * 上传数据的基站MAC地址
	 */
	private String gatewayMac;
	/**
	 * 上传数据的基站是否可以用于连接蓝牙终端
	 */
	private boolean gatewayConnectable;
//	/**
//	 * 数据来源，tencent_iot,custom_mqtt
//	 */
//	private String from;
//	/**
//	 * 网关类型，cassia,easyway
//	 */
//	private String gatewayType;
}
