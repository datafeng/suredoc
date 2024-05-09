package cn.suredoc.sdk.device.protocol.protobuf.utils;

import java.util.ArrayList;
import java.util.List;

import com.google.protobuf.ByteString;
import com.google.protobuf.ProtocolStringList;

public class ProtobufUtils {

	/**
	 * 转换为int列表
	 * 
	 * @param byteString
	 * @return
	 */
	public static List<Integer> toIntegerList(ByteString byteString) {
		if (byteString == null || byteString.isEmpty()) {
			return null;
		}
		List<Integer> result = new ArrayList<>();
		byteString.forEach(value -> {
			result.add(value.intValue());
		});
		return result;
	}

	/**
	 * 转换为String列表
	 * 
	 * @param list
	 * @return
	 */
	public static List<String> toStringList(ProtocolStringList list) {
		if (list == null || list.isEmpty()) {
			return null;
		}
		List<String> result = new ArrayList<>();
		list.forEach(value -> {
			result.add(value);
		});
		return result;
	}

	/**
	 * 转换为无符号int列表
	 * 
	 * @param byteString
	 * @return
	 */
	public static List<Integer> toUnsignedIntegerList(ByteString byteString) {
		if (byteString == null || byteString.isEmpty()) {
			return null;
		}
		List<Integer> intList = new ArrayList<>();
		byteString.forEach(value -> {
			intList.add(Byte.toUnsignedInt(value));
		});
		return intList;
	}

}
