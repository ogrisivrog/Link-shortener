package ru.study.shortener.service;

import java.security.SecureRandom;

public class UrlShortener {
  private static final String A = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
  private final SecureRandom r = new SecureRandom();

  public String generate() {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < 7; i++) b.append(A.charAt(r.nextInt(A.length())));
    return b.toString();
  }
}
