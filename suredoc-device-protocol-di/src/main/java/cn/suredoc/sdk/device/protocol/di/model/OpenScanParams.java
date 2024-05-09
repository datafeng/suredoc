package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class OpenScanParams implements Serializable {
	private static final long serialVersionUID = -2481440530063749916L;
	/**
	 * (Mandatory): one or multiple gateway’s MAC address
	 */
	private List<String> aps;
	/**
	 * (Optional): 0 or 1. It means which chip to scan
	 */
	private int chip = 0;
	/**
	 * (Optional): 0 or 1. 0 means enable passive scanning; 1 means enable active
	 * scanning
	 */
	private int active = 1;
	/**
	 * (Optional): filter for device name
	 */
	private String filter_name = "mioPOD*,Mio*,JC-*";
	/**
	 * (Optional): filter for device MAC
	 */
	private String filter_mac;
	/**
	 * (Optional): filter for device UUID
	 */
	private String filter_uuid;
	/**
	 * (Optional): filter for device RSSI
	 */
	private Integer filter_rssi;
	/**
	 * (Optional): filter for duplicates devices
	 */
	private Integer filter_duplicates;
	/**
	 * filter value with data xx from offset yy<br>
	 * eg:[{"offset":"1","data":"1EFF06"},{"offset":"1","data":"020106"}]<br>
	 * eg:{"offset":"1","data":"1EFF06"}
	 */
	private String filter_value;

}
