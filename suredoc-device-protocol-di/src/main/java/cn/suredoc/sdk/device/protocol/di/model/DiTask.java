package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DiTask implements Serializable {
	private static final long serialVersionUID = 2749413876218785642L;
	/**
	 * 任务创建时间（毫秒时间戳）
	 */
	private long createTime = System.currentTimeMillis();
	/**
	 * 任务类型，参考：DiTaskType
	 */
	private int type;
	/**
	 * 任务状态，参考：DiTaskStatus
	 */
	private int status;
	/**
	 * 过期时间（毫秒时间戳）
	 */
	private long expireAt;
	/**
	 * 任务更新时间（毫秒时间戳）
	 */
	private long updateTime;
	/**
	 * 任务参数
	 */
	private Object taskParams;

	public enum DiTaskType {
		跳绳清零倒计时一分钟(1),

		同步MioPOD用户信息(2), 激活MioPOD(3),

		拉取MioBand手环数据(4),

		拉取MioPOD数据(5),

		跳绳OTA(6),

		手环OTA(7),
		
		拉取跳绳数据(8),
		
		读取MioPOD电量(9)

		;

		int code;

		DiTaskType(int code) {
			this.code = code;
		}

		public Integer code() {
			return this.code;
		}

		/**
		 * 解析枚举
		 * 
		 * @param code 编码
		 * @return 任务类型
		 */
		public static DiTaskType parse(Object code) {
			DiTaskType[] enums = DiTaskType.class.getEnumConstants();
			for (DiTaskType t : enums) {
				if (t.code().equals(code)) {
					return t;
				}
			}
			return null;
		}

	}

	public enum DiTaskStatus {
		待处理(0),

		进行中(1),

		成功(2),

		失败(3);

		int code;

		DiTaskStatus(int code) {
			this.code = code;
		}

		public Integer code() {
			return this.code;
		}

	}

}
