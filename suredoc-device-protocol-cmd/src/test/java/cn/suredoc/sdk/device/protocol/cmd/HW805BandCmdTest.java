package cn.suredoc.sdk.device.protocol.cmd;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import cn.suredoc.sdk.device.protocol.base.utils.HexUtils;
import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.AppLayerData;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.SimpleCmd;
import cn.suredoc.sdk.device.protocol.cmd.HW805BandCmd.TransportLayerData;

public class HW805BandCmdTest {

	@Test
	public void parseTransportLayerData() {
		List<String> list = Arrays.asList("ff000c000205100101010126", "ff2006000227", "ff000f000101100801045f33f237e8",
				"ff2006000126", "ff000b0002041000020022", "ff2006000227", "ff8014000604100901460852c35a800000710065",
				"ff81146e006f00700852c36890000075007200dd", "ff82147300740852c376a0000079007600770015",
				"ff8314780852c384b000007d007a007b007c0855", "ffc41152c392c0000081007e007f008039", "ff200600062b");
		StringBuilder td = new StringBuilder();
		for (String hex : list) {
			TransportLayerData data = TransportLayerData.parseFromHex(hex);
			System.out.println("传输层：" + JsonUtils.toJson(data));
			td.append(HexUtils.toHex(data.getPayload()));
			System.out.println("传输层HEX：" + data.toHex());
			if (data.getIdentifierData().isSingle() || data.getIdentifierData().isFinish()) {
				System.out.println("应用层HEX：" + td.toString());
				AppLayerData tld = AppLayerData.parseFromHex(td.toString());
				System.out.println("应用层：" + JsonUtils.toJson(tld));
				System.out.println("应用层HEX：" + tld.toHex());
				td = new StringBuilder();
			}
		}

	}

	@Test
	public void parseAppLayerData() {
		AppLayerData tld = AppLayerData.parseFromHex("000A04100901100268AFC4500800000268AFC630020000");
		System.out.println("应用层：" + JsonUtils.toJson(tld));
		System.out.println("应用层HEX：" + tld.toHex());
	}

	@Test
	public void parseSimpleCmd() {
		SimpleCmd tld = SimpleCmd.parseFromHex("D2060A01B497");
		System.out.println("简单协议：" + JsonUtils.toJson(tld));
		System.out.println("简单协议HEX：" + tld.toHex());
	}

}
