package cn.suredoc.sdk.device.protocol.di.mqtt;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.Security;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.common.MqttException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MqttUtils {
	private static final int threads = Runtime.getRuntime().availableProcessors() * 2;// 默认线程数
	private static final ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(threads);

	/**
	 * 异步周期性执行任务
	 * 
	 * @param runnable 任务
	 * @param delay    延迟时间，单位：秒
	 * @param period   周期，单位：秒
	 */
	public static void executePeriod(Runnable runnable, int delay, int period) {
		scheduledExecutorService.scheduleAtFixedRate(runnable, delay, period, TimeUnit.SECONDS);
	}

	/**
	 * 自动重连
	 * 
	 * @param client
	 * @param period 重连周期，单位：秒
	 * @throws MqttException
	 */
	public static void autoReconnect(final MqttAsyncClient client, int period) throws MqttException {
		executePeriod(() -> {
			if (!client.isConnected()) {
				log.info(client.getClientId() + " reconnecting.");
				try {
					client.reconnect();
				} catch (MqttException e) {
					log.warn("reconnect failed." + e.getMessage());
				}
			}
		}, period, period);
	}

	/**
	 * tlsVersion=TLSv1.2
	 * 
	 * @param caTruststoreFilePath ca证书keystore
	 * @param p12CertPath          p12客户端证书
	 * @param truststorePassword   ca证书密钥
	 * @param certPassword         p12客户端证书密钥
	 * @return
	 * @throws Exception
	 */
	public static SSLSocketFactory getSocketFactory(String caTruststoreFilePath, String p12CertPath,
			String truststorePassword, String certPassword) {
		return getSocketFactory(caTruststoreFilePath, p12CertPath, truststorePassword, certPassword, "TLSv1.2");
	}

	/**
	 * 
	 * @param caTruststoreFilePath ca证书keystore
	 * @param p12CertPath          p12客户端证书
	 * @param truststorePassword   ca证书密钥
	 * @param certPassword         p12客户端证书密钥
	 * @param tlsVersion           tls版本
	 * @return
	 * @throws Exception
	 */
	public static SSLSocketFactory getSocketFactory(String caTruststoreFilePath, String p12CertPath,
			String truststorePassword, String certPassword, String tlsVersion) {
		Security.addProvider(new BouncyCastleProvider());
		SSLContext context = null;
		try {
			KeyStore ks = KeyStore.getInstance("pkcs12");
			ks.load(new FileInputStream(new File(p12CertPath)), certPassword.toCharArray());
			KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
			kmf.init(ks, certPassword.toCharArray());

			KeyStore truststore = KeyStore.getInstance("jks");
			truststore.load(new FileInputStream(new File(caTruststoreFilePath)), truststorePassword.toCharArray());
			TrustManagerFactory truststoreKmf = TrustManagerFactory
					.getInstance(TrustManagerFactory.getDefaultAlgorithm());
			truststoreKmf.init(truststore);

			context = SSLContext.getInstance(tlsVersion);
			context.init(kmf.getKeyManagers(), truststoreKmf.getTrustManagers(), new SecureRandom());
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		return context.getSocketFactory();
	}

	/**
	 * tlsVersion=TLSv1.2
	 * 
	 * @param caTruststoreFilePath ca证书keystore
	 * @param p12CertPath          p12客户端证书
	 * @param truststorePassword   ca证书密钥
	 * @param certPassword         p12客户端证书密钥
	 * @return
	 * @throws Exception
	 */
	public static SSLSocketFactory getSocketFactory(byte[] caTruststore, byte[] p12Cert, String truststorePassword,
			String certPassword) {
		return getSocketFactory(caTruststore, p12Cert, truststorePassword, certPassword, "TLSv1.2");
	}

	/**
	 * 
	 * @param caTruststore       ca证书keystore
	 * @param p12Cert            p12客户端证书
	 * @param truststorePassword ca证书密钥
	 * @param certPassword       p12客户端证书密钥
	 * @param tlsVersion         tls版本
	 * @return
	 * @throws Exception
	 */
	public static SSLSocketFactory getSocketFactory(byte[] caTruststore, byte[] p12Cert, String truststorePassword,
			String certPassword, String tlsVersion) {
		Security.addProvider(new BouncyCastleProvider());
		SSLContext context = null;
		try {
			KeyStore ks = KeyStore.getInstance("pkcs12");
			ks.load(new ByteArrayInputStream(p12Cert), certPassword.toCharArray());
			KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
			kmf.init(ks, certPassword.toCharArray());

			KeyStore truststore = KeyStore.getInstance("jks");
			truststore.load(new ByteArrayInputStream(caTruststore), truststorePassword.toCharArray());
			TrustManagerFactory truststoreKmf = TrustManagerFactory
					.getInstance(TrustManagerFactory.getDefaultAlgorithm());
			truststoreKmf.init(truststore);

			context = SSLContext.getInstance(tlsVersion);
			context.init(kmf.getKeyManagers(), truststoreKmf.getTrustManagers(), new SecureRandom());
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		return context.getSocketFactory();
	}

	/**
	 * 获取连接选项
	 * 
	 * @param mqttClientConfig 客户端配置
	 * @return
	 * @throws MqttException
	 */
	public static MqttConnectionOptions getMqttConnectionOptions(MqttClientConfig mqttClientConfig)
			throws MqttException {
		MqttConnectionOptions conOpt = new MqttConnectionOptions();
		conOpt.setConnectionTimeout(mqttClientConfig.getConnectionTimeout());
		conOpt.setAutomaticReconnect(mqttClientConfig.isAutoReconnect());
		conOpt.setCleanStart(mqttClientConfig.isCleanSession());
		conOpt.setKeepAliveInterval(mqttClientConfig.getKeepAliveInterval());
		conOpt.setMaxReconnectDelay(mqttClientConfig.getMaxReconnectDelay());
		if (!StringUtils.isEmpty(mqttClientConfig.getUserName())) {
			conOpt.setUserName(mqttClientConfig.getUserName());
		}
		if (!StringUtils.isEmpty(mqttClientConfig.getPassword())) {
			conOpt.setPassword(mqttClientConfig.getPassword().getBytes());
		}
		if (mqttClientConfig.getSocketFactory() != null) {
			conOpt.setSocketFactory(mqttClientConfig.getSocketFactory());
			conOpt.setHttpsHostnameVerificationEnabled(false);
		}
		return conOpt;
	}

}
