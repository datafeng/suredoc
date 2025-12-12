package cn.suredoc.sdk.device.protocol.cmd;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.junit.jupiter.api.Test;

import com.google.protobuf.InvalidProtocolBufferException;

import cn.hutool.core.date.CalendarUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.base.utils.UUIDUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.CmdData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.LinkLayerData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ConnectNegotiationParm_t;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.GetFileListRsp_t;
import cn.suredoc.sdk.device.protocol.protobuf.utils.ProtobufUtils;

public class MioBandCmdTest {

	@Test
	public void buildSetUserInfo() throws ParseException {
		Date birthday = DateUtils.parseDate("1990-01-20", "yyyy-MM-dd");
		Calendar calendar = CalendarUtil.calendar(birthday);
		int year = calendar.get(Calendar.YEAR);
		int month = calendar.get(Calendar.MONTH) + 1;
		int day = calendar.get(Calendar.DAY_OF_MONTH);
		System.out.println("year:" + year + ",month:" + month + ",day:" + day);

	}

	@Test
	public void buildMtuRequest() {
		TransportLayerData mtuRequest = MioBandCmd.buildMtuRequest(0, 244);
		System.out.println("传输层：" + mtuRequest.toHex());
		List<LinkLayerData> mtuLayer = mtuRequest.toLinkLayerData(23);
		for (LinkLayerData linkLayerData : mtuLayer) {
			String message = linkLayerData.toHex();
			System.out.println("链路层：" + message);
		}

	}

	@Test
	public void buildReadDeviceBatteryRequest() {
		TransportLayerData request = MioBandCmd.buildReadDeviceBatteryRequest(0);
		System.out.println("传输层：" + request.toHex());
		List<LinkLayerData> layerData = request.toLinkLayerData(23);
		for (LinkLayerData linkLayerData : layerData) {
			String message = linkLayerData.toHex();
			System.out.println("链路层：" + message);
		}

	}

	@Test
	public void buildBindRequest() {
		TransportLayerData request = MioBandCmd.buildBindRequest(0, UUIDUtils.uuid(), "");
		System.out.println("传输层：" + request.toHex());
		List<LinkLayerData> layerData = request.toLinkLayerData(23);
		for (LinkLayerData linkLayerData : layerData) {
			String message = linkLayerData.toHex();
			System.out.println("链路层：" + message);
		}

	}

	@Test
	public void parseLinkLayerData() {
		List<String> list = Arrays.asList("030011000A0100000500AAAA008108F401E50364E3");
		StringBuilder td = new StringBuilder();
		for (String hex : list) {
			LinkLayerData data = LinkLayerData.parseFromHex(hex);
			System.out.println(JsonUtils.toJson(data));
			td.append(HexUtils.toHex(data.getPayload()));
		}
		System.out.println("传输层：" + td.toString());
		TransportLayerData tld = TransportLayerData.parseFromHex(td.toString());
		System.out.println(JsonUtils.toJson(tld));
		CmdData cmd = MioBandCmd.CmdData.parseFromHex(HexUtils.toHex(tld.getPayload()));
		if (cmd.getCategory() == 0 && cmd.getCmd() == 1 + 0x80) {
			// mtu
			ConnectNegotiationParm_t mtuInfo = null;
			try {
				mtuInfo = ConnectNegotiationParm_t.parseFrom(cmd.getPayload());
			} catch (InvalidProtocolBufferException e) {
				return;
			}
			System.out.println("mtu:" + mtuInfo.getMaxTransimissionUnit());
		}

	}

	@Test
	public void handleGetFileListRsp() {
		byte[][] bytes = ArrayUtil.split(HexUtils.toByteArray(
				"05000e006e000a0100006200aaaa088112137274000110005f6176675f6865617274726174652e680002100072121368745f6176675f686561727472000310006174652e6872121372745f7270745f680004100065617274726174652e6872121368745f000510007270745f6865617274726174652e687202061000120a68725f746573742e68725f405df0"),
				20);
		List<String> list = new ArrayList<String>();
		for (byte[] b : bytes) {
			list.add(HexUtils.toHex(b));
		}
		StringBuilder td = new StringBuilder();
		for (String hex : list) {
			LinkLayerData data = LinkLayerData.parseFromHex(hex);
			System.out.println(JsonUtils.toJson(data));
			td.append(HexUtils.toHex(data.getPayload()));
		}
		System.out.println("传输层：" + td.toString());

		TransportLayerData tld = TransportLayerData.parseFromHex(td.toString());
		System.out.println(JsonUtils.toJson(tld));
		CmdData cmd = MioBandCmd.CmdData.parseFromHex(HexUtils.toHex(tld.getPayload()));
		System.out.println(cmd.getCategory() + "," + cmd.getCmd());
		if (cmd.getCategory() == 8 && cmd.getCmd() == 1 + 0x80) {
			// mtu
			GetFileListRsp_t fileListResponse = null;
			try {
				fileListResponse = GetFileListRsp_t.parseFrom(cmd.getPayload());
			} catch (Exception e) {
				e.printStackTrace();
				return;
			}
			if (!CollectionUtils.isEmpty(fileListResponse.getFileListList())) {
				List<String> fileList = ProtobufUtils.toStringList(fileListResponse.getFileListList());
				System.out.println("【获取文件列表】，文件列表:" + JsonUtils.toJson(fileList));
			}
		}

	}
}
