package com.shortlink.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "shortlink")
public class ShortLinkProperties {
    private String domain = "http://s.lk";
    private int shortCodeLength = 7;
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public int getShortCodeLength() { return shortCodeLength; }
    public void setShortCodeLength(int shortCodeLength) { this.shortCodeLength = shortCodeLength; }
}
