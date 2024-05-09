package cn.suredoc.sdk.device.protocol.base.utils;

public class MacUtils {

	/**
	 * mac添加:
	 * 
	 * @param mac
	 * @return
	 */
	public static String convertMac(String mac) {
		if (mac.contains(":")) {
			return mac;
		}
		return mac.replaceAll("(.{2})", ":$1").substring(1);
	}

}
