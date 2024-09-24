package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONValidator;
import com.alibaba.fastjson.JSONValidator.Type;

import cn.suredoc.sdk.device.protocol.base.utils.JsonUtils;
import lombok.Getter;
import lombok.Setter;

/**
 * <code>
 * {
    "nodes": [{
        "type": "random",
        "bdaddrs": {
            "bdaddr": "EF:A3:E6:94:CD:2D",
            "bdaddType": "random"
        },
        "chipId": 0,
        "handle": "",
        "name": "",
        "connectionState": "connected",
        "id": "EF:A3:E6:94:CD:2D",
        "pairStatus":"paired"
    }]
}
</code>
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class DeviceConnectionState implements Serializable {

	private static final long serialVersionUID = 6780113977803225721L;

	private List<DeviceConnectionStateInfo> nodes;

	/**
	 * 已连接的设备MAC列表
	 * 
	 * @return 已连接的设备MAC列表
	 */
	public List<String> getConnectedMacList() {
		if (this.getNodes() == null || this.getNodes().isEmpty()) {
			return null;
		}
		List<String> connectedDeviceMacList = this.getNodes().stream()
				.filter(o -> "connected".equals(o.getConnectionState())).map(o -> o.getId().replaceAll(":", ""))
				.collect(Collectors.toList());
		return connectedDeviceMacList;
	}

	public static DeviceConnectionState parseFromJson(String json) {
		JSONObject jsonObject = JSONObject.parseObject(json);
		if (!jsonObject.containsKey("nodes")) {
			return null;
		}
		Type type = JSONValidator.from(jsonObject.getString("nodes")).getType();
		if (type == null || type != Type.Array) {
			return null;
		}
		return JsonUtils.toBean(json, DeviceConnectionState.class);
	}

	@Setter
	@Getter
	public static class DeviceConnectionStateInfo implements Serializable {
		private static final long serialVersionUID = -6071649405324386445L;
		private String type;
		private BleDeviceAddress bdaddrs;
		private Integer chipId;
		private String handle;
		private String name;
		private String connectionState;
		private String id;
		private String pairStatus;
	}

}
