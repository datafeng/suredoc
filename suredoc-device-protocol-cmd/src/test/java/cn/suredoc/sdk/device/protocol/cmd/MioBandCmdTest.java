package cn.suredoc.sdk.device.protocol.cmd;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.InvalidProtocolBufferException;

import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.CmdData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.LinkLayerData;
import cn.suredoc.sdk.device.protocol.cmd.MioBandCmd.TransportLayerData;
import cn.suredoc.sdk.device.protocol.protobuf.mioband.MioBandPB.ConnectNegotiationParm_t;

public class MioBandCmdTest {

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
}
