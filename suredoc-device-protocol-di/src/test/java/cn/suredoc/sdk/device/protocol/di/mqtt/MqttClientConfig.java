package cn.suredoc.sdk.device.protocol.di.mqtt;

import javax.net.SocketFactory;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.common.MqttException;

import lombok.Getter;
import lombok.Setter;

/**
 * MQTT客户端配置
 * 
 * @author grit
 *
 */
@Setter
@Getter
public class MqttClientConfig {
	/**
	 * MQTT服务器地址
	 */
	private String brokerUrl;
	/**
	 * 账号
	 */
	private String userName;
	/**
	 * 密码
	 */
	private String password;
	/**
	 * 客户端ID，每个连接唯一
	 */
	private String clientId;
	/**
	 * true：不消费离线消息,false：消费离线消息，默认不消费离线消息
	 */
	private boolean cleanSession = true;
	/**
	 * 连接超时时间，单位：秒
	 */
	private int connectionTimeout = 10;

	/**
	 * 消息回调
	 */
	private MqttCallback mqttCallback;
	/**
	 * 回调时会返回，可为空
	 */
	private Object userContext;
	/**
	 * 自动重连
	 */
	private boolean autoReconnect = true;
	/**
	 * 检测连接是否可用间隔，单位：秒
	 */
	private int keepAliveInterval = 60;
	/**
	 * 最大重连延迟时间，单位：毫秒
	 */
	private int maxReconnectDelay = 128000;
	/**
	 * 数据持久化目录,为空时不持久化
	 */
	private String dataDir;

	private SocketFactory socketFactory;

	/**
	 * 获取连接选项
	 * 
	 * @return
	 * @throws MqttException
	 */
	public MqttConnectionOptions toMqttConnectionOptions() throws MqttException {
		MqttConnectionOptions conOpt = new MqttConnectionOptions();
		conOpt.setConnectionTimeout(this.getConnectionTimeout());
		conOpt.setAutomaticReconnect(this.isAutoReconnect());
		conOpt.setCleanStart(this.isCleanSession());
		conOpt.setKeepAliveInterval(this.getKeepAliveInterval());
		conOpt.setMaxReconnectDelay(this.getMaxReconnectDelay());
		if (!StringUtils.isEmpty(this.getUserName())) {
			conOpt.setUserName(this.getUserName());
		}
		if (!StringUtils.isEmpty(this.getPassword())) {
			conOpt.setPassword(this.getPassword().getBytes());
		}
		if (this.getSocketFactory() != null) {
			conOpt.setSocketFactory(this.getSocketFactory());
			conOpt.setHttpsHostnameVerificationEnabled(false);
		}
		return conOpt;
	}

}
