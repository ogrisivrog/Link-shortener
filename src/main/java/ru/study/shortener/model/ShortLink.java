package ru.study.shortener.model;

import java.time.Instant;

public class ShortLink {
  private String code, originalUrl, ownerId;
  private int clickLimit, clicks;
  private Instant createdAt, expiresAt;

  public ShortLink() {}

  public ShortLink(String c, String u, String o, int l, Instant a, Instant e) {
    code = c;
    originalUrl = u;
    ownerId = o;
    clickLimit = l;
    createdAt = a;
    expiresAt = e;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String v) {
    code = v;
  }

  public String getOriginalUrl() {
    return originalUrl;
  }

  public void setOriginalUrl(String v) {
    originalUrl = v;
  }

  public String getOwnerId() {
    return ownerId;
  }

  public void setOwnerId(String v) {
    ownerId = v;
  }

  public int getClickLimit() {
    return clickLimit;
  }

  public void setClickLimit(int v) {
    clickLimit = v;
  }

  public int getClicks() {
    return clicks;
  }

  public void setClicks(int v) {
    clicks = v;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant v) {
    createdAt = v;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(Instant v) {
    expiresAt = v;
  }

  public boolean expired(Instant n) {
    return !expiresAt.isAfter(n);
  }

  public boolean exhausted() {
    return clicks >= clickLimit;
  }
}
