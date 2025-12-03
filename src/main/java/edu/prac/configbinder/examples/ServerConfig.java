package edu.prac.configbinder.examples;

import edu.prac.configbinder.annotations.ConfigKey;
import edu.prac.configbinder.annotations.DefaultValue;
import edu.prac.configbinder.annotations.Prefix;
import edu.prac.configbinder.annotations.Required;

/**
 * example server configuration bound from properties/env/system properties
 */
@Prefix("server")
public final class ServerConfig {
  @ConfigKey("host") @Required private final String host; // must be provided, no default value
  @ConfigKey("port") @DefaultValue("8080") private final int port;

  private ServerConfig(Builder b) {
    this.host = b.host;
    this.port = b.port;
  }

  public String getHost() { return host; }
  public int getPort() { return port; }

  public static Builder builder() { return new Builder(); }
  public static final class Builder {
    private String host;
    private int port;

    public Builder withHost(String host) { this.host = host; return this; }
    public Builder withPort(int port) { this.port = port; return this; }

    public ServerConfig build() { return new ServerConfig(this); }
  }
}
