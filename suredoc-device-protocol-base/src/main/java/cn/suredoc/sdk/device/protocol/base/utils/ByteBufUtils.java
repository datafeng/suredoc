package cn.suredoc.sdk.device.protocol.base.utils;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.UnpooledByteBufAllocator;

public class ByteBufUtils {

	public static ByteBuf getDefaultByteBuf() {
		return UnpooledByteBufAllocator.DEFAULT.buffer();
	}

	/**
	 * 释放缓存
	 * 
	 * @param byteBuf 缓存
	 */
	public static void release(ByteBuf byteBuf) {
		if (byteBuf == null) {
			return;
		}
		try {
			byteBuf.release();
		} catch (Exception e) {
		}
	}
}
