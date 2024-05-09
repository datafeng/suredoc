package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * 
 * <code>
 {
            "bdaddr": "EF:A3:E6:94:CD:2D",
            "bdaddType": "random"
 }
 </code>
 * 
 * @author grit
 *
 */
@Getter
@Setter
public class BleDeviceAddress implements Serializable {
	private static final long serialVersionUID = -5746645548506068184L;
	/**
	 * MAC地址
	 */
	private String bdaddr;
	/**
	 * random/public
	 */
	private String bdaddType;
}
