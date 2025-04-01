package cn.suredoc.sdk.device.protocol.di.ac.excluded;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import cn.suredoc.sdk.device.protocol.di.ac.handler.MioBandHandler;

/**
 * 手环指令测试
 * 
 * @author grit
 *
 */
public class MioBandHandlerTest extends BaseDIClientTest {

	private MioBandHandler mioBandHandler = new MioBandHandler();

	/**
	 * <b>发起拉取手环数据指令</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code>
	 */
	@Test
	public void pullData() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, miobandMac)) {
			throw new IllegalArgumentException("gatewayMac and miobandMac is required.");
		}
		long start = System.currentTimeMillis();
		boolean connected = diClient.connectMioBand(gatewayMac, miobandMac);
		System.out.println(miobandMac + ":" + connected);
		if (!connected) {
			return;
		}
		System.out.println("连接耗时：" + (System.currentTimeMillis() - start));
		// 连接成功后协商MTU
		mioBandHandler.onConnected(gatewayMac, miobandMac);
		// 休眠等待连接事件协商MTU
		Thread.sleep(3000);
		mioBandHandler.pullData(gatewayMac, miobandMac);
	}

	/**
	 * <b>断开手环连接</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiobandMac=C32905020621</code>
	 */
	@Test
	public void disconnectMioBand() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, miobandMac)) {
			throw new IllegalArgumentException("gatewayMac and miobandMac is required.");
		}
		// 断开连接
		diClient.disconnectBleDevice(gatewayMac, miobandMac);
	}
}
