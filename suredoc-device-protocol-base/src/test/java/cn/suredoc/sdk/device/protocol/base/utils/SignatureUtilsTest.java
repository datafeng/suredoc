package cn.suredoc.sdk.device.protocol.base.utils;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class SignatureUtilsTest {

	/**
	 * 参考资料：https://cloud.tencent.com/document/product/634/14448
	 */
	@Test
	public void isValidSignature() {
		String signature = "c259ed29ec13ba7c649fe0893007401a36e70453";
		String token = "aaa";
		String timestamp = "1604458421";
		String nonce = "IkOaKMDalrAzUTxC";
		boolean validSignature = SignatureUtils.isValidSignature(signature, token, timestamp, nonce);
		assertTrue(validSignature);
	}
}
