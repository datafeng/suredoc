package cn.suredoc.sdk.device.protocol.di.ac;

import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import cn.suredoc.sdk.device.protocol.di.api.IACService;
import cn.suredoc.sdk.device.protocol.di.client.DIClient;
import cn.suredoc.sdk.device.protocol.di.model.ACAccessToken;

public class ACService implements IACService {
	// AC地址URL
	String acUrl = System.getProperty("acUrl");
	// 网关地址URL
	String gatewayUrl = System.getProperty("gatewayUrl");
	// AC API访问KEY
	private String accessKey = System.getProperty("accessKey");
	// AC API访问密钥
	private String accessSecret = System.getProperty("accessSecret");

	protected DIClient diClient;
	private ACAccessToken accessToken;
	private Date accessTokenExpireAt;

	public ACService() {
		this.initDIClient();
	}

	/**
	 * 获取基站数据采集客户端
	 * 
	 * @return
	 */
	private void initDIClient() {
		if (diClient != null) {
			return;
		}
		if (!StringUtils.isEmpty(gatewayUrl)) {
			diClient = DIClient.builder().gatewayUrl(gatewayUrl).build();
			return;
		}
		if (StringUtils.isAnyEmpty(acUrl, accessKey, accessSecret)) {
			return;
		}
		diClient = DIClient.builder().acUrl(acUrl).acService(this).build();
	}

	@Override
	public String getAccessToken(String acUrl) {
		return this.getAccessToken();
	}

	/**
	 * 获取AC访问令牌，TODO cache
	 * 
	 * @return
	 */
	public String getAccessToken() {
		if (StringUtils.isAnyEmpty(acUrl, accessKey, accessSecret)) {
			return null;
		}
		if (accessToken != null && accessTokenExpireAt != null && accessTokenExpireAt.after(new Date())) {
			return accessToken.getAccess_token();
		}
		accessToken = diClient.login(accessKey, accessSecret);
		accessTokenExpireAt = new Date(System.currentTimeMillis() + accessToken.getExpires_in() * 1000);
		return accessToken.getAccess_token();
	}
}
