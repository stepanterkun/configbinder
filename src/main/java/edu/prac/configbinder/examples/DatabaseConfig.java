package edu.prac.configbinder.examples;

import edu.prac.configbinder.annotations.ConfigKey;
import edu.prac.configbinder.annotations.DefaultValue;
import edu.prac.configbinder.annotations.Prefix;
import edu.prac.configbinder.annotations.Required;

/**
 * example database configuration bound from properties/env/system properties
 */
@Prefix("db")
public final class DatabaseConfig {
  @ConfigKey("url") @Required private final String url;
  @ConfigKey("username") @DefaultValue("root") private final String username;
  @ConfigKey("password") @Required private final String password;
  @ConfigKey("pool.maxSize") @DefaultValue("10") private final int poolMaxSize;

  private DatabaseConfig(Builder b) {
      this.url = b.url;
      this.username = b.username;
      this.password = b.password;
      this.poolMaxSize = b.poolMaxSize;
  }

  public String getUrl() { return url; }
  public String getUsername() { return username; }
  public String getPassword() { return password; }
  public int getPoolMaxSize() { return poolMaxSize; }

  public static Builder builder() { return new Builder(); }
  public static final class Builder {
    private String url;
    private String username;
    private String password;
    private int poolMaxSize;

    public Builder withUrl(String url) { this.url = url; return this; }
    public Builder withUsername(String username) { this.username = username; return this; }
    public Builder withPassword(String password) { this.password = password; return this; }
    public Builder withPoolMaxSize(int v) { this.poolMaxSize = v; return this; }

    public DatabaseConfig build() { return new DatabaseConfig(this); }
  }
}
