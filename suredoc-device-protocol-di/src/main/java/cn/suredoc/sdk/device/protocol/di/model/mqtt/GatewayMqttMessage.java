package cn.suredoc.sdk.device.protocol.di.model.mqtt;

import java.io.Serializable;

import org.apache.commons.lang3.StringUtils;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONValidator;
import com.alibaba.fastjson.JSONValidator.Type;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class GatewayMqttMessage implements Serializable {
	private static final long serialVersionUID = 87522842487579805L;
	private String id;
	private String action;
	private Long timestamp;
	private String gateway;
	private Object data;

	public static GatewayMqttMessage parseFromJsonString(String jsonString) {
		if (StringUtils.isEmpty(jsonString)) {
			return null;
		}
		JSONValidator jsonValidator = JSONValidator.from(jsonString);

		if (jsonValidator.getType() == null || !Type.Object.equals(jsonValidator.getType())) {
			return null;
		}
		GatewayMqttMessage mqttMessage = JSONObject.parseObject(jsonString, GatewayMqttMessage.class);
		if (StringUtils.isEmpty(mqttMessage.getAction())) {
			return mqttMessage;
		}
		JSONObject jsonObject = JSONObject.parseObject(jsonString);
		if (!jsonObject.containsKey("data")) {
			return mqttMessage;
		}
		switch (mqttMessage.getAction()) {
		case "data.connection_state":
			mqttMessage.setData(jsonObject.getJSONArray("data").toJavaList(DeviceConnectionState.class));
			break;
		case "data.notification":
			mqttMessage.setData(jsonObject.getJSONArray("data").toJavaList(DeviceNotificationEvent.class));
			break;
		}
		return mqttMessage;
	}

}
