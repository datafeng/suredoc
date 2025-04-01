package cn.suredoc.sdk.device.protocol.di.ac.excluded;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.di.ac.handler.MiopodHandler;

public class MiopodHandlerTest extends BaseDIClientTest {
	MiopodHandler handler = new MiopodHandler();

	@Test
	public void handleBlob() {
		handler.handleBlob("ab1234567890", "F50B338CDAB1", "88501206393133383732C483");
	}

	/**
	 * <b>发起拉取心率带数据指令</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiopodMac=F50B338CDAB1</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiopodMac=F50B338CDAB1</code>
	 */
	@Test
	public void pullMiopodData() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, miopodMac)) {
			throw new IllegalArgumentException("gatewayMac and miopodMac is required.");
		}
		long start = System.currentTimeMillis();
		boolean connected = diClient.connectMioPOD(gatewayMac, miopodMac);
		System.out.println(miopodMac + ":" + connected);
		if (!connected) {
			return;
		}
		System.out.println("连接耗时：" + (System.currentTimeMillis() - start));
		Thread.sleep(3000);

		// 订阅通知 响应数据handle=51
		boolean success = false;
		success = diClient.openNotify(gatewayMac, miopodMac, MioPODCmd.GET_OPEN_NOTIFY_WRITE_HANDLE);
		assertTrue(success);

		int sid = 3;

		// GET 配对 ，响应数据handle=51
//		success = diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.pair(sid));
//		assertTrue(success);
//		System.out.println("按一下MIOPOD按键~");
		// 按一下MIOPOD
		Thread.sleep(10000);

		// GET 验证 ，响应数据handle=51
		success = diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.identification(sid));
		assertTrue(success);

		// GET 获取设备信息 ，响应数据handle=51
		success = diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.GET_WRITE_HANDLE, MioPODCmd.getDeviceInfo(sid));
		assertTrue(success);

		// 订阅通知，响应数据handle=56
		success = diClient.openNotify(gatewayMac, miopodMac, MioPODCmd.POST_OPEN_NOTIFY_WRITE_HANDLE);
		System.out.println("POST_OPEN_NOTIFY:" + success);
		assertTrue(success);
		// POST 同步信息，响应数据handle=56
		List<BlobData> syncInfo = MioPODCmd.syncInfo(sid);
		for (BlobData cmd : syncInfo) {
			success = diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.POST_WRITE_HANDLE, cmd.toHex());
			assertTrue(success);
		}
		// 订阅通知
		// 订阅设备PUSH的数据，响应数据handle=61
		success = diClient.openNotify(gatewayMac, miopodMac, MioPODCmd.PUSH_OPEN_NOTIFY_WRITE_HANDLE);
		System.out.println("PUSH_OPEN_NOTIFY:" + success);

		// POST 震动提醒设置，响应数据handle=56
//		List<BlobData> shakeSetting = MioPODCmd.shakeSetting(sid, false);
//		for (BlobData cmd : shakeSetting) {
//			diClient.writeHex(gatewayMac, miopodMac, MioPODCmd.POST_WRITE_HANDLE, cmd.toHex());
//		}
	}

	/**
	 * <b>断开连接</b><br>
	 * 本地网关启动参数示例：
	 * <code>-DgatewayUrl=http://192.168.250.148 -DgatewayMac=CC1BE0E318B0 -DmiopodMac=F50B338CDAB1</code><br>
	 * AC管理启动参数示例：
	 * <code>-DacUrl=http://ac.xxx.com -DaccessKey=123 -DaccessSecret=456 -DgatewayMac=CC1BE0E318B0 -DmiopodMac=F50B338CDAB1</code>
	 */
	@Test
	public void disconnectMiopod() throws Exception {
		if (diClient == null) {
			return;
		}
		if (StringUtils.isAnyEmpty(gatewayMac, miopodMac)) {
			throw new IllegalArgumentException("gatewayMac and miopodMac is required.");
		}
		// 断开连接
		diClient.disconnectBleDevice(gatewayMac, miopodMac);
	}
}
