package cn.suredoc.sdk.device.protocol.broadcast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import cn.hutool.core.util.RandomUtil;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.broadcast.dto.RopeRecordDto;
import cn.suredoc.sdk.device.protocol.broadcast.dto.YanHeBandRecordDto;
import cn.suredoc.sdk.device.protocol.cmd.RopeCmd;
import cn.suredoc.sdk.device.protocol.dto.RopeRecordA2Dto;

public class DeviceProtocolDecoderTest {

	@Test
	public void decodeRopeDataA2() {
		String mac = "AABBCCDDEEFF";
		// 生成跳绳数据
		RopeRecordA2Dto dto = new RopeRecordA2Dto();
		dto.setMac(mac);// 设备MAC地址
		// 模式，0：倒计时跳，1：倒计数跳，2：自由跳，3：团队测试
		dto.setMode(3);
		// 跳绳次数
		Integer nums = RandomUtil.randomInt(100, 130);
		dto.setNums(nums);
		// 跳绳状态
		dto.setStatus(0x03);
		dto.setTime(System.currentTimeMillis() / 1000);
		// 历史每秒跳绳个数
		dto.setHistoryNums(Arrays.asList(1, 2, 2, 1, 0, 1, 2, 2, 3, 1, 2, 1, 2, 2, 1, 0, 1, 2, 2, 3));
		// 历史每秒绊绳个数
		dto.setHistoryTripWireNums(
				Arrays.asList(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0));
		System.out.println(JSONObject.toJSONString(dto));
		String data = RopeCmd.generateRopeRecordA2Cmd(dto);
		System.out.println(data);

		RopeRecordDto result = DeviceProtocolDecoder.decodeRopeData(data);
		System.out.println(JSON.toJSONString(result));
		System.out.println(JSON.toJSONString(result.getHistoryNums().size()));
		System.out.println(JSON.toJSONString(result.getHistoryTripWireNums().size()));
		assertEquals(result.getNums(), nums);
		assertEquals(result.getMac(), mac);
		assertEquals(result.getBeginTime(), dto.getTime());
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

	@Test
	public void decodeYanHeRecord() {
		YanHeBandRecordDto decodeYanHeRecord = DeviceProtocolDecoder
				.decodeYanHeRecord("14FFD10859303036594D32333135303033333700010809594D3030333337");
		System.out.println(JsonUtils.toJson(decodeYanHeRecord));
	}

}
