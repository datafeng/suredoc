package cn.suredoc.sdk.device.protocol.cmd;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSONObject;

import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;

public class MioPODCmdTest {

	@Test
	public void parseBlob() {
		BlobData blob = MioPODCmd.BlobData.parseFromHex("88501206393133383732C483");
		System.out.println(JSONObject.toJSONString(blob));

	}

	@Test
	public void identification() {
		System.out.println(MioPODCmd.identification(1));

	}

}
