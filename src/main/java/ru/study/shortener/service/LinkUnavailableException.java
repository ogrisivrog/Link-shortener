package ru.study.shortener.service;

public class LinkUnavailableException extends RuntimeException {
  public LinkUnavailableException(String m) {
    super(m);
  }
}
