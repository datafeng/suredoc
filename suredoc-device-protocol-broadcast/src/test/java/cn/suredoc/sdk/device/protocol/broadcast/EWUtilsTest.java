package cn.suredoc.sdk.device.protocol.broadcast;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSON;

import cn.suredoc.sdk.device.protocol.broadcast.dto.BleRecordDto;

public class EWUtilsTest {

	@Test
	public void testParseBleData3() {
		String jsonString = "[{\"time\":\"2023/07/31 13:53:06.123\",\"id\":\"C9182E3ADA4E\",\"total\":\"1\"},{\"mac\":\"C32905020621\",\"ch\":\"39\",\"rssi\":\"-77\",\"adv\":\"0201060DFFC3290502062125004F66000009094D696F2042616E64030300AC\",\"rsp\":\"09094D696F2042616E64\"},{\"mac\":\"FCA000009369\",\"ch\":\"37\",\"rssi\":\"-39\",\"adv\":\"0201060302D0FF06094A432D3241\",\"rsp\":\"1DFFFCA069930000A0FC003C000000000026000900030001000900000000\"},{\"mac\":\"FF015B682F17\",\"ch\":\"39\",\"rssi\":\"-48\",\"adv\":\"02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837\",\"rsp\":\"05160D180155\"}]";
		BleRecordDto bleData = EWUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

	@Test
	public void testParseBleData4() {
		String jsonString = "{\"payload\":[{\"time\":\"2023/07/31 13:53:06.123\",\"id\":\"C9182E3ADA4E\",\"total\":\"1\"},{\"mac\":\"C32905020621\",\"ch\":\"39\",\"rssi\":\"-77\",\"adv\":\"0201060DFFC3290502062125004F66000009094D696F2042616E64030300AC\",\"rsp\":\"09094D696F2042616E64\"},{\"mac\":\"FCA000009369\",\"ch\":\"37\",\"rssi\":\"-39\",\"adv\":\"0201060302D0FF06094A432D3241\",\"rsp\":\"1DFFFCA069930000A0FC003C000000000026000900030001000900000000\"},{\"mac\":\"FF015B682F17\",\"ch\":\"39\",\"rssi\":\"-48\",\"adv\":\"02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837\",\"rsp\":\"05160D180155\"}],\"timemills\":1690782786000, \"seq\":32583252, \"timestamp\":1690782786, \"topic\":\"MH3XT83XXN/CC1BE0E15E3C/event\", \"devicename\":\"CC1BE0E15E3C\", \"productid\":\"MH3XT83XXN\"}";
		BleRecordDto bleData = EWUtils.parseBleData(jsonString);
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
		String jsonString = "{\"payload\":[{\"id\":\"C9182E3ADA4E\",\"time\":\"2023/08/30 14:01:26.574792\",\"total\":\"14\"},{\"adv\":\"02010607FFEFB840F41E16030300AC\",\"ch\":\"39\",\"mac\":\"EFB840F41E16\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-76\"},{\"adv\":\"02010607FFC69205020605030300AC\",\"ch\":\"39\",\"mac\":\"C69205020605\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-62\"},{\"adv\":\"02010607FFEFB840F4122F030300AC\",\"ch\":\"39\",\"mac\":\"EFB840F4122F\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-64\"},{\"adv\":\"02010607FFC38905020694030300AC\",\"ch\":\"39\",\"mac\":\"C38905020694\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-72\"},{\"adv\":\"02010607FFEFB840F41416030300AC\",\"ch\":\"39\",\"mac\":\"EFB840F41416\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-67\"},{\"adv\":\"02010607FFC3AB05020658030300AC\",\"ch\":\"39\",\"mac\":\"C3AB05020658\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-69\"},{\"adv\":\"02010607FFC30305020665030300AC\",\"ch\":\"37\",\"mac\":\"C30305020665\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-68\"},{\"adv\":\"02010605030D1801A607FFE162912A12550D096D696F504F44203034363635\",\"ch\":\"37\",\"mac\":\"E162912A1255\",\"rsp\":\"05160D180148\",\"rssi\":\"-71\"},{\"adv\":\"02010605030D1801A607FFC234065C45EB0D096D696F504F44203034313930\",\"ch\":\"37\",\"mac\":\"C234065C45EB\",\"rsp\":\"05160D1801A5\",\"rssi\":\"-63\"},{\"adv\":\"02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837\",\"ch\":\"38\",\"mac\":\"FF015B682F17\",\"rsp\":\"05160D180149\",\"rssi\":\"-63\"},{\"adv\":\"02010605030D1801A607FF34E4C7CCF9D10D096D696F504F44203132313933\",\"ch\":\"37\",\"mac\":\"D1F9CCC7E434\",\"rsp\":\"05160D180166\",\"rssi\":\"-56\"},{\"adv\":\"02010607FFEFB840F40D17030300AC\",\"ch\":\"38\",\"mac\":\"EFB840F40D17\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-71\"},{\"adv\":\"02010607FFC32905020621030300AC\",\"ch\":\"38\",\"mac\":\"C32905020621\",\"rsp\":\"09094D696F2042616E64\",\"rssi\":\"-64\"},{\"adv\":\"02010605030D1801A607FF288B2434BED00D096D696F504F44203132313938\",\"ch\":\"37\",\"mac\":\"D0BE34248B28\",\"rsp\":\"05160D180144\",\"rssi\":\"-60\"}],\"timemills\":1693375286596, \"seq\":25084264, \"timestamp\":1693375286, \"topic\":\"Z3B60VSN5V/C9182E3ADA4E/event\", \"devicename\":\"C9182E3ADA4E\", \"productid\":\"Z3B60VSN5V\"}";
		BleRecordDto bleData = EWUtils.parseBleData(jsonString);
		System.out.println(JSON.toJSONString(bleData));
		assertNotNull(bleData);
		assertNotNull(bleData.getGatewayMac());
		assertNotNull(bleData.getUploadTime());
		assertNotNull(bleData.getHrList());
		assertNotNull(bleData.getMiopodHrList());
		assertNotNull(bleData.getRopeList());
	}

}
