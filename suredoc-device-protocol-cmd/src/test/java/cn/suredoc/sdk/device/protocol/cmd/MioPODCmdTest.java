package cn.suredoc.sdk.device.protocol.cmd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.apache.commons.lang3.ArrayUtils;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson.JSONObject;

import cn.hutool.core.util.HexUtil;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.BlobData;
import cn.suredoc.sdk.device.protocol.cmd.MioPODCmd.RequestOrAckData;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.RealTimeData;
import cn.suredoc.sdk.device.protocol.protobuf.miopod.MioPODPB.SynRecordProgress;

public class MioPODCmdTest {

	@Test
	public void parseBlob() {
		BlobData blob = MioPODCmd.BlobData.parseFromHex("88501206393133383732C483");
		System.out.println(JSONObject.toJSONString(blob));
	}

	@Test
	public void parseSynRecordProgress() throws Exception {
		// 同步进度
		BlobData blob = MioPODCmd.BlobData.parseFromHex("8057185EE131");
		System.out.println(JSONObject.toJSONString(blob));
		SynRecordProgress record = MioPODPB.SynRecordProgress
				.parseFrom(Arrays.copyOfRange(blob.getBlob(), 0, blob.getBlob().length - 2));
		System.out.println(record.getProgress() + "," + record.getRecordTotal() + "," + record.getRecordCount());

		// ack
		RequestOrAckData requestBlobData = new RequestOrAckData();
		requestBlobData.setOid(blob.getOid());
		requestBlobData.setSid(blob.getSid());
		requestBlobData.setStatus(RequestOrAckData.ING_STATUS);
		requestBlobData.setSeq(blob.getSeq());
		System.out.println(requestBlobData.toHex());
	}

	@Test
	public void parseRealTimeData() throws Exception {
		// 运动实时心率
		BlobData blob = MioPODCmd.BlobData.parseFromHex("8051081210C704205B30A52F40A52F480806FC00");
		System.out.println(JSONObject.toJSONString(blob));
		byte[] bytes = blob.getBlob();
		byte[] blogBytes = Arrays.copyOf(bytes, bytes.length - 2);
		// validate crc16
		byte[] crc16Arr = Arrays.copyOfRange(bytes, bytes.length - 2, bytes.length);
		// 小端，倒序
		ArrayUtils.reverse(crc16Arr);
		long crc16InData = HexUtil.hexToLong(HexUtil.encodeHexStr(crc16Arr));
		long crc16 = MioPODCmd.crc16(blogBytes);
		if (crc16 != crc16InData) {
			System.out.println("invalid crc16 in data:" + crc16InData + ",crc16:" + crc16);
			return;
		}
		System.out.println(HexUtils.toHex(blob.getBlob()));
		RealTimeData record = MioPODPB.RealTimeData
				.parseFrom(Arrays.copyOfRange(blob.getBlob(), 0, blob.getBlob().length - 2));
		System.out.println(record.getHeartRate() + "," + record.getWorkoutTime());

	}

	@Test
	public void identification() {
		System.out.println(MioPODCmd.identification(1));
	}

	@Test
	public void testApiUrl() {
		String apiUrl = "/gatt/nodes/F5:0B:33:8C:DA:B1/services/0000180f-0000-1000-8000-00805f9b34fb/characteristics/00002a19-0000-1000-8000-00805f9b34fb/value";
		assertTrue(apiUrl.matches("^/gatt/nodes/[\\w:]{17}/services/[\\w-]{36}/characteristics/[\\w-]{36}/value$"));
		String mac = apiUrl.split("/")[3].replaceAll(":", "");
		System.out.println(mac);
		assertEquals("F50B338CDAB1", mac);
	}

}
