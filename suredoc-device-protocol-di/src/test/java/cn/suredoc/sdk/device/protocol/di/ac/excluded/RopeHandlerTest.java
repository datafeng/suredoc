package cn.suredoc.sdk.device.protocol.di.ac.excluded;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import cn.suredoc.sdk.device.protocol.di.ac.handler.RopeHandler;

/**
 * 跳绳指令测试
 * 
 * @author grit
 *
 */
public class RopeHandlerTest extends BaseDIClientTest {

	private RopeHandler ropeHandler = new RopeHandler();

	/**
	 * <b>发起拉取跳绳数据指令</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DropeMac=FCA000000006</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DropeMac=FCA000000006</code>
	 */
	@Test
	public void pullData() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, ropeMac)) {
			throw new IllegalArgumentException("gatewayMac and ropeMac is required.");
		}
		long start = System.currentTimeMillis();
		boolean connected = diClient.connectMioRope(gatewayMac, ropeMac);
		System.out.println(ropeMac + ":" + connected);
		if (!connected) {
			return;
		}
		System.out.println("连接耗时：" + (System.currentTimeMillis() - start));
		// 连接成功事件
		ropeHandler.onConnected(gatewayMac, ropeMac);
		ropeHandler.pullData(gatewayMac, ropeMac);
	}

	/**
	 * <b>断开跳绳连接</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DropeMac=FCA000000006</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DropeMac=FCA000000006</code>
	 */
	@Test
	public void disconnect() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, ropeMac)) {
			throw new IllegalArgumentException("gatewayMac and ropeMac is required.");
		}
		// 断开连接
		diClient.disconnectBleDevice(gatewayMac, ropeMac);
	}
}
