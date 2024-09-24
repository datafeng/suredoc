package cn.suredoc.sdk.device.protocol.di.api;

public interface IACService {
	/**
	 * 获取AC访问令牌
	 * 
	 * @param acUrl AC地址
	 * @return AC访问令牌
	 */
	String getAccessToken(String acUrl);

}
