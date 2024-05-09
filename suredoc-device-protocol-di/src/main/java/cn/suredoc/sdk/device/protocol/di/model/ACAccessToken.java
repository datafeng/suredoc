package cn.suredoc.sdk.device.protocol.di.model;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ACAccessToken implements Serializable {

	private static final long serialVersionUID = 6681463954788320050L;
	private String token_type;
	private String access_token;
	private int expires_in;

}
