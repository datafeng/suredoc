package cn.suredoc.sdk.device.protocol.base.utils;

import java.util.UUID;

/**
 * UUID工具类
 * 
 * @author
 *
 */
public class UUIDUtils {
	/**
	 * 获取UUID，不含"-"
	 * 
	 * @return
	 */
	public static String uuid() {
		return UUID.randomUUID().toString().replaceAll("-", "");
	}

}
