package cn.suredoc.sdk.device.protocol.di.ac.excluded;

import cn.suredoc.sdk.device.protocol.di.ac.ACService;

public class BaseDIClientTest extends ACService {
	// 网关MAC地址：示例：CC1BE0E318B0
	protected String gatewayMac = System.getProperty("gatewayMac");
	// Mio手环MAC，示例：C32905020621
	protected String miobandMac = System.getProperty("miobandMac");
	// 跳绳MAC，示例：FCA000000001
	protected String ropeMac = System.getProperty("ropeMac");
	// MioPOD心率带MAC，示例：FE758196D608
	protected String miopodMac = System.getProperty("miopodMac");

}
