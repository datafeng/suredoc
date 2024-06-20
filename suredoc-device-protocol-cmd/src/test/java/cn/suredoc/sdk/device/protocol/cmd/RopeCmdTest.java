package cn.suredoc.sdk.device.protocol.cmd;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSONObject;

import cn.hutool.core.util.RandomUtil;
import cn.suredoc.sdk.device.protocol.dto.RopeRecordA2Dto;

public class RopeCmdTest {
	@Test
	public void generateRopeRecordA2Cmd() {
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
		String hex = RopeCmd.generateRopeRecordA2Cmd(dto);
		System.out.println(hex);
	}
}
