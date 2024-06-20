package cn.suredoc.sdk.device.protocol.dto;

import java.io.Serializable;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RopeRecordA2Dto implements Serializable {
	private static final long serialVersionUID = -659438581357048831L;
	/**
	 * 倒计时模式
	 */
	public static final int COUNT_DOWN_TIME_MODE = 0;
	/**
	 * 倒计数模式
	 */
	public static final int COUNT_DOWN_MODE = 1;
	/**
	 * 自由跳模式
	 */
	public static final int FREE_MODE = 2;
	/**
	 * 团队测试模式
	 */
	public static final int ACCUMULATIVE_TOTAL_MODE = 3;

	/**
	 * 设备mac
	 */
	private String mac;
	/**
	 * 跳绳次数
	 */
	private int nums;
	/**
	 * 模式，0：倒计时跳，1：倒计数跳，2：自由跳，3：团队测试
	 */
	private int mode;
	/**
	 * 跳绳状态，烧码后，未开始跳绳该字段值 为0x01，跳绳中为0x03，跳绳结束为0x05。
	 */
	private int status;
	/**
	 * 跳绳时间戳，秒级
	 */
	private long time;
	/**
	 * 历史每秒跳绳个数（团队测试模式），索引=0为当前秒跳绳次数，后面的数据依次往前倒推，共20个数
	 */
	private List<Integer> historyNums;
	/**
	 * 历史每秒绊绳个数（团队测试模式），索引=0为当前秒绊绳次数，后面的数据依次往前倒推，共24个数
	 */
	private List<Integer> historyTripWireNums;
}
