package cn.suredoc.sdk.device.protocol.broadcast;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSON;

import cn.suredoc.sdk.device.protocol.broadcast.dto.BleRecordDto;

public class DeviceProtocolUtilsTest {

	@Test
	public void testEWUtils1() {
		String jsonString = "[{\"time\":\"2023/07/31 13:53:06.123\",\"id\":\"C9182E3ADA4E\",\"total\":\"1\"},{\"mac\":\"C32905020621\",\"ch\":\"39\",\"rssi\":\"-77\",\"adv\":\"0201060DFFC3290502062125004F66000009094D696F2042616E64030300AC\",\"rsp\":\"09094D696F2042616E64\"},{\"mac\":\"FCA000009369\",\"ch\":\"37\",\"rssi\":\"-39\",\"adv\":\"0201060302D0FF06094A432D3241\",\"rsp\":\"1DFFFCA069930000A0FC003C000000000026000900030001000900000000\"},{\"mac\":\"FF015B682F17\",\"ch\":\"39\",\"rssi\":\"-48\",\"adv\":\"02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837\",\"rsp\":\"05160D180155\"}]";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testEWUtils2() {
		String jsonString = "{\"payload\":[{\"time\":\"2023/07/31 13:53:06.123\",\"id\":\"C9182E3ADA4E\",\"total\":\"1\"},{\"mac\":\"C32905020621\",\"ch\":\"39\",\"rssi\":\"-77\",\"adv\":\"0201060DFFC3290502062125004F66000009094D696F2042616E64030300AC\",\"rsp\":\"09094D696F2042616E64\"},{\"mac\":\"FCA000009369\",\"ch\":\"37\",\"rssi\":\"-39\",\"adv\":\"0201060302D0FF06094A432D3241\",\"rsp\":\"1DFFFCA069930000A0FC003C000000000026000900030001000900000000\"},{\"mac\":\"FF015B682F17\",\"ch\":\"39\",\"rssi\":\"-48\",\"adv\":\"02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837\",\"rsp\":\"05160D180155\"}],\"timemills\":1690782786000, \"seq\":32583252, \"timestamp\":1690782786, \"topic\":\"MH3XT83XXN/CC1BE0E15E3C/event\", \"devicename\":\"CC1BE0E15E3C\", \"productid\":\"MH3XT83XXN\"}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData() {
		String jsonString = "{\"payload\":[{\"bdaddrs\":[{\"bdaddr\":\"C2:34:06:5C:45:EB\",\"bdaddrType\":\"random\"}],\"evtType\":4,\"name\":\"mioPOD 04190\",\"rssi\":-54,\"scanData\":\"05160D18014B\",\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"adData\":\"0DFFC3290502062102004F580000\",\"bdaddrs\":[{\"bdaddr\":\"C3:29:05:02:06:21\",\"bdaddrType\":\"random\"}],\"evtType\":0,\"name\":\"Mio Band\",\"rssi\":-51,\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"adData\":\"02010607FFC38105020618030300AC\",\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":0,\"name\":\"Mio Band\",\"rssi\":-56,\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":4,\"name\":\"Mio Band\",\"rssi\":-56,\"scanData\":\"09094D696F2042616E64\",\"timestamp\":\"2022-12-12 11:25:10.027 CST\"},{\"adData\":\"1DFFFCA1022222222200003C00FB0600003C000C00050005000601040102\",\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":0,\"name\":\"JC-1\",\"rssi\":-57,\"timestamp\":\"2022-12-12 11:25:10.038 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":4,\"name\":\"JC-1\",\"rssi\":-56,\"scanData\":\"1DFFFCA1022222222200003C00FB06000005000600010003000000000000\",\"timestamp\":\"2022-12-12 11:25:10.042 CST\"}],\"timemills\":1670815510846, \"seq\":32583252, \"timestamp\":1670815510, \"topic\":\"MH3XT83XXN/CC1BE0E15E3C/event\", \"devicename\":\"CC1BE0E15E3C\", \"productid\":\"MH3XT83XXN\"}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData2() {
		String jsonString = "{\"payload\":[{\"adData\":\"02010607FFC38105020618030300AC\",\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":0,\"name\":\"Mio Band\",\"rssi\":-56,\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":4,\"name\":\"Mio Band\",\"rssi\":-56,\"scanData\":\"09094D696F2042616E64\",\"timestamp\":\"2022-12-12 11:25:10.027 CST\"},{\"adData\":\"1DFFFCA1022222222200003C00FB06000005000600010003000000000000\",\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":0,\"name\":\"JC-1\",\"rssi\":-57,\"timestamp\":\"2022-12-12 11:25:10.038 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":4,\"name\":\"JC-1\",\"rssi\":-56,\"scanData\":\"1DFFFCA1022222222200003C00FB0600003C000C00050005000601040102\",\"timestamp\":\"2022-12-12 11:25:10.042 CST\"}],\"timemills\":1670815510846, \"seq\":32583252, \"timestamp\":1670815510, \"topic\":\"MH3XT83XXN/CC1BE0E15E3C/event\", \"devicename\":\"CC1BE0E15E3C\", \"productid\":\"MH3XT83XXN\"}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData3() {
		String jsonString = "[{\"adData\":\"02010607FFC38105020618030300AC\",\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":0,\"name\":\"Mio Band\",\"rssi\":-56,\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":4,\"name\":\"Mio Band\",\"rssi\":-56,\"scanData\":\"09094D696F2042616E64\",\"timestamp\":\"2022-12-12 11:25:10.027 CST\"},{\"adData\":\"1DFFFCA1022222222200003C00FB06000005000600010003000000000000\",\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":0,\"name\":\"JC-1\",\"rssi\":-57,\"timestamp\":\"2022-12-12 11:25:10.038 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":4,\"name\":\"JC-1\",\"rssi\":-56,\"scanData\":\"1DFFFCA1022222222200003C00FB0600003C000C00050005000601040102\",\"timestamp\":\"2022-12-12 11:25:10.042 CST\"}]";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
//		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData4() {
		String jsonString = "{\"payload\":[{\"adData\":\"02010607FFC38105020618030300AC\",\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":0,\"name\":\"Mio Band\",\"rssi\":-56,\"timestamp\":\"2022-12-12 11:25:10.023 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"C3:81:05:02:06:18\",\"bdaddrType\":\"random\"}],\"evtType\":4,\"name\":\"Mio Band\",\"rssi\":-56,\"scanData\":\"09094D696F2042616E64\",\"timestamp\":\"2022-12-12 11:25:10.027 CST\"},{\"adData\":\"1DFFFCA1022222222200003C00FB06000005000600010003000000000000\",\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":0,\"name\":\"JC-1\",\"rssi\":-57,\"timestamp\":\"2022-12-12 11:25:10.038 CST\"},{\"bdaddrs\":[{\"bdaddr\":\"00:22:22:22:22:02\",\"bdaddrType\":\"public\"}],\"evtType\":4,\"name\":\"JC-1\",\"rssi\":-56,\"scanData\":\"17FFFCA236050000A0FC0322130000080001221123344554321200000000\",\"timestamp\":\"2022-12-12 11:25:10.042 CST\"}],\"timemills\":1670815510846, \"seq\":32583252, \"timestamp\":1670815510, \"topic\":\"MH3XT83XXN/CC1BE0E15E3C/event\", \"devicename\":\"CC1BE0E15E3C\", \"productid\":\"MH3XT83XXN\"}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData5() {
		String jsonString = "[{\"bdaddrs\":[{\"bdaddr\":\"FC:A0:00:03:49:63\",\"bdaddrType\":\"public\"}],\"rssi\":-37,\"evtType\":4,\"name\":\"JC-3N\",\"scanData\":\"1DFFFCA263490300A0FC03D3120000300103000000000000000022520001\",\"timestamp\":\"2024-05-06 03:15:10.687 GMT\"}]";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData6() {
		String jsonString = "[{\"bdaddrs\":[{\"bdaddr\":\"FC:A0:00:00:00:06\",\"bdaddrType\":\"public\"}],\"rssi\":-37,\"evtType\":4,\"name\":\"JC-1\",\"scanData\":\"0201060302D0FF05094A432D310000000000000000000000000000\",\"adData\":\"1EFFFCA206000000A0FC036F9C316700000100000000000000000000000000\",\"timestamp\":\"2024-05-06 03:15:10.687 GMT\"}]";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleDataMqtt1() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":599413,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"FC:A0:00:00:00:06\",\"bdaddrType\":\"public\"}],\"rssi\":-50,\"evtType\":4,\"name\":\"JC-1\",\"scanData\":\"1DFFFCA106000000A0FC003C002A8C9F6526001D00060003001D00000000\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleDataCH1JC() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":599413,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"FC:A0:00:00:00:06\",\"bdaddrType\":\"public\"}],\"rssi\":-50,\"evtType\":4,\"name\":\"CH-1JC\",\"scanData\":\"1DFFFCA106000000A0FC003C002A8C9F6526001D00060003001D00000000\"}]}";
		// 手环广播名
		String miobandNameRegex = DeviceProtocolUtils.DEFAULT_MIOBAND_NAME_REGEX;
		// 跳绳广播名
		String ropeNameRegex = "JC-.*|CH-.*";
		// 心率带广播名
		String miopodNameRegex = DeviceProtocolUtils.DEFAULT_MIOPOD_NAME_REGEX;
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString, miobandNameRegex, ropeNameRegex,
				miopodNameRegex);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleDataMqtt2() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":359313,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"F5:85:81:80:C3:04\",\"bdaddrType\":\"random\"}],\"rssi\":-47,\"evtType\":4,\"name\":\"mioPOD 05084\",\"scanData\":\"05160D180000\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getMiopodHrList());
	}

	@Test
	public void testParseBleDataMqtt3() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":516087,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"C3:29:05:02:06:21\",\"bdaddrType\":\"random\"}],\"rssi\":-44,\"evtType\":3,\"name\":\"Mio Band\",\"adData\":\"0201060DFFC3290502062102004F58000009094D696F2042616E64030300AC\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
	}

	@Test
	public void testParseHw805() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":1756106664664,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"EF:B8:40:F4:12:12\",\"bdaddrType\":\"random\"}],\"rssi\":-61,\"evtType\":0,\"name\":\"Mio Band\",\"adData\":\"02010607FFEFB840F41212030300AC\"},{\"bdaddrs\":[{\"bdaddr\":\"EF:B8:40:F4:12:12\",\"bdaddrType\":\"random\"}],\"rssi\":-60,\"evtType\":4,\"name\":\"Mio Band\",\"scanData\":\"09094D696F2042616E64\"},{\"bdaddrs\":[{\"bdaddr\":\"C1:23:66:38:C9:F5\",\"bdaddrType\":\"random\"}],\"rssi\":-66,\"evtType\":4,\"name\":\"mioPOD 12590\",\"scanData\":\"05160D180000\"},{\"bdaddrs\":[{\"bdaddr\":\"C6:50:44:3A:77:48\",\"bdaddrType\":\"random\"}],\"rssi\":-70,\"evtType\":4,\"name\":\"mioPOD 12592\",\"scanData\":\"05160D180000\"},{\"bdaddrs\":[{\"bdaddr\":\"F2:92:7D:C2:43:65\",\"bdaddrType\":\"random\"}],\"rssi\":-83,\"evtType\":0,\"name\":\"Mio Band\",\"adData\":\"02010607FFF2927DC24365030300AC\"},{\"bdaddrs\":[{\"bdaddr\":\"D7:6B:75:FC:D7:4E\",\"bdaddrType\":\"random\"}],\"rssi\":-60,\"evtType\":4,\"name\":\"mioPOD 04905\",\"scanData\":\"05160D180000\"},{\"bdaddrs\":[{\"bdaddr\":\"E7:46:F1:0D:7D:0F\",\"bdaddrType\":\"random\"}],\"rssi\":-79,\"evtType\":4,\"name\":\"mioPOD 12587\",\"scanData\":\"05160D180000\"},{\"bdaddrs\":[{\"bdaddr\":\"C5:87:C9:CF:1B:25\",\"bdaddrType\":\"random\"}],\"rssi\":-69,\"evtType\":0,\"name\":\"HW805-0661912\",\"adData\":\"0E0948573830352D3036363139313202010603030D1807FF00002C77645F\"},{\"bdaddrs\":[{\"bdaddr\":\"C5:87:C9:CF:1B:25\",\"bdaddrType\":\"random\"}],\"rssi\":-69,\"evtType\":4,\"name\":\"HW805-0661912\",\"scanData\":\"\"},{\"bdaddrs\":[{\"bdaddr\":\"DB:95:66:9D:A5:D3\",\"bdaddrType\":\"random\"}],\"rssi\":-73,\"evtType\":4,\"name\":\"mioPOD 12600\",\"scanData\":\"05160D180000\"},{\"bdaddrs\":[{\"bdaddr\":\"C1:06:71:01:04:95\",\"bdaddrType\":\"random\"}],\"rssi\":-69,\"evtType\":0,\"name\":\"Mio Band\",\"adData\":\"02010607FFC10671010495030300AC\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getHw805HrList());
		assertNotNull(bleData.getMiopodHrList());
	}

	@Test
	public void testParseSuredocBleDataMqtt() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":516087,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"C3:29:05:02:06:21\",\"bdaddrType\":\"random\"}],\"rssi\":-44,\"evtType\":3,\"name\":\"Mio Band\",\"adData\":\"0DFFC3290502062154004C5E0000\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
	}

	@Test
	public void testParseSuredocBleDataMqtt2() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":516087,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"F2927DC24365\",\"bdaddrType\":\"random\"}],\"rssi\":-44,\"evtType\":3,\"name\":\"Mio Band\",\"adData\":\"07FFF2927DC24365\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
	}

	@Test
	public void testParseSuredocBleDataMqtt3() {
		String jsonString = "{\"id\":\"\",\"action\":\"data.scan\",\"timestamp\":599413,\"gateway\":\"CC:1B:E0:E3:14:A8\",\"data\":[{\"bdaddrs\":[{\"bdaddr\":\"D0:63:43:DA:EE:A9\",\"bdaddrType\":\"random\"}],\"rssi\":-50,\"evtType\":4,\"name\":\"YM00337\",\"scanData\":\"14FFD10859303036594D32333135303033333700010809594D3030333337\"}]}";
		BleRecordDto bleData = DeviceProtocolUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
//		assertNotNull(bleData.getHrList());
	}

}
