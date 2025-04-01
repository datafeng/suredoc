package cn.suredoc.sdk.device.protocol.di.mqtt;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttActionListener;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.persist.MqttDefaultFilePersistence;
import org.eclipse.paho.mqttv5.common.MqttException;

import lombok.extern.slf4j.Slf4j;

/**
 * MQTT客户端工厂类
 * 
 * @author grit
 *
 */
@Slf4j
public class MqttClientFactory {

	/**
	 * 新建客户端连接
	 * 
	 * @param mqttClientConfig 客户端配置
	 * @return
	 * @throws MqttException
	 */
	public MqttAsyncClient newClient(MqttClientConfig mqttClientConfig) throws MqttException {
		MqttDefaultFilePersistence dataStore = null;
		if (!StringUtils.isEmpty(mqttClientConfig.getDataDir())) {
			dataStore = new MqttDefaultFilePersistence(mqttClientConfig.getDataDir());
		}
		MqttAsyncClient client = new MqttAsyncClient(mqttClientConfig.getBrokerUrl(), mqttClientConfig.getClientId(),
				dataStore);
		MqttConnectionOptions conOpt = MqttUtils.getMqttConnectionOptions(mqttClientConfig);
		if (mqttClientConfig.getMqttCallback() != null) {
			client.setCallback(mqttClientConfig.getMqttCallback());
		}
		MqttActionListener conListener = new MqttActionListener() {
			public void onSuccess(IMqttToken asyncActionToken) {
				log.info("clientId:【" + client.getClientId() + "】connected");
			}

			public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
				log.error("clientId:【" + client.getClientId() + "】connect failed:" + exception);
			}
		};

		log.info("Connecting to 【" + client.getServerURI() + "】client ID【" + client.getClientId() + "】");
		client.connect(conOpt, mqttClientConfig.getUserContext(), conListener)
				.waitForCompletion(mqttClientConfig.getConnectionTimeout() * 1000);
		return client;
	}
}
