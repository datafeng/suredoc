package cn.suredoc.sdk.device.protocol.broadcast;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSON;

import cn.suredoc.sdk.device.protocol.broadcast.dto.RopeRecordDto;

public class DeviceProtocolDecoderTest {

	@Test
	public void decodeRopeDataA2() {
		String data = "1EFFFCA243820200A0FC03F413000006000300000000000000000000000000";
		RopeRecordDto result = DeviceProtocolDecoder.decodeRopeData(data);
		System.out.println(JSON.toJSONString(result));
		System.out.println(JSON.toJSONString(result.getHistoryNums().size()));
		System.out.println(JSON.toJSONString(result.getHistoryTripWireNums().size()));
	}

	@Test
	public void getName() {
		String name = DeviceProtocolDecoder.getName("0201060DFFC3290502062125004F66000009094D696F2042616E64030300AC");
		System.out.println(name);
		assertTrue(name.startsWith("Mio"));
		name = DeviceProtocolDecoder.getName("0201060302D0FF06094A432D3241");
		System.out.println(name);
		assertTrue(name.startsWith("JC-"));
		name = DeviceProtocolDecoder.getName("02010605030D1801A607FF172F685B01FF0D096D696F504F44203132323837");
		System.out.println(name);
		assertTrue(name.startsWith("mioPOD"));
	}

	@Test
	public void testByte() {
		// 已烧码
		// 未开始跳绳
		System.out.println(Integer.parseInt("00000001", 2));
		// 跳绳中
		System.out.println(Integer.parseInt("00000011", 2));
		// 跳绳结束
		System.out.println(Integer.parseInt("00000101", 2));

		String str3 = StringUtils.leftPad(Integer.toBinaryString(3), 4, "0");
		System.out.println(str3);
		String str5 = StringUtils.leftPad(Integer.toBinaryString(5), 4, "0");
		System.out.println(str5);
		System.out.println(str3.concat(str5));
		int i = Integer.valueOf(str3.concat(str5), 2);
		System.out.println(i);
		System.out.println(Integer.toHexString(i));
	}

}
