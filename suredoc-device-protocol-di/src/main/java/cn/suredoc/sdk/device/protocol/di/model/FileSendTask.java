package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;

import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.FileSendRequest_t;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class FileSendTask implements Serializable {
	private static final long serialVersionUID = 3306603046307362369L;
	/**
	 * 任务id，用于标识改传输任务，多文件同时传输时可区分不同任务,发起方随机生成与当前进行中的任务不同的id.
	 */
	long taskId;
	/**
	 * 文件类型，枚举值，详见8.7
	 * 文件类型定义;1：log文件;2：表盘文件;3：心率记录文件;4：血氧记录文件;5：睡眠记录文件;6:运动报告文件;7:日常活动;8:运动心率文件;12:七天活动历史汇总;13:静息心率;
	 */
	int fileType;
	/**
	 * 文件名称，不带路径
	 */
	String filename;
	/**
	 * 文件大小，单位：字节
	 */
	long fileSize;
	/**
	 * 文件的md5校验值
	 */
	String md5;

	public static FileSendTask fromFileSendRequest(FileSendRequest_t fileSendRequest) {
		FileSendTask fileSendTask = new FileSendTask();
		fileSendTask.setFilename(fileSendRequest.getFilename());
		fileSendTask.setTaskId(fileSendRequest.getTaskId());
		fileSendTask.setFileSize(fileSendRequest.getFileSize());
		fileSendTask.setFileType(fileSendRequest.getFileType());
		fileSendTask.setMd5(HexUtils.toHex(fileSendRequest.getMd5().toByteArray()));
		return fileSendTask;
	}
}
