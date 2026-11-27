package ru.study.shortener.service;

import java.net.URI;
import java.time.*;
import java.util.*;
import ru.study.shortener.model.ShortLink;
import ru.study.shortener.repository.LinkRepository;

public class LinkService {
  private final LinkRepository repo;
  private final UrlShortener gen;
  private final Clock clock;
  private final Duration ttl;
  private final int defaultLimit;
  private final String base;

  public LinkService(LinkRepository r, UrlShortener g, Clock c, Duration t, int d, String b) {
    if (t.isZero() || t.isNegative() || d < 1)
      throw new IllegalArgumentException("TTL и лимит должны быть положительными");
    repo = r;
    gen = g;
    clock = c;
    ttl = t;
    defaultLimit = d;
    base = b.endsWith("/") ? b : b + "/";
  }

  public synchronized ShortLink create(String url, String owner, Integer limit) {
    validate(url);
    if (owner == null || owner.isBlank())
      throw new IllegalArgumentException("UUID пользователя не задан");
    int n = limit == null ? defaultLimit : limit;
    if (n < 1) throw new IllegalArgumentException("Лимит должен быть больше нуля");
    String code;
    do {
      code = gen.generate();
    } while (repo.find(code).isPresent());
    Instant now = clock.instant();
    ShortLink l = new ShortLink(code, url, owner, n, now, now.plus(ttl));
    repo.save(l);
    return l;
  }

  public synchronized String visit(String code) {
    ShortLink l =
        repo.find(code).orElseThrow(() -> new LinkUnavailableException("Ссылка не найдена"));
    if (l.expired(clock.instant())) {
      repo.delete(code);
      notify(l, "срок действия истёк");
      throw new LinkUnavailableException("Срок действия ссылки истёк");
    }
    if (l.exhausted()) throw new LinkUnavailableException("Лимит переходов исчерпан");
    l.setClicks(l.getClicks() + 1);
    repo.save(l);
    if (l.exhausted()) notify(l, "лимит переходов исчерпан");
    return l.getOriginalUrl();
  }

  public synchronized List<ShortLink> list(String owner) {
    cleanupExpired();
    return repo.findAll().stream().filter(l -> l.getOwnerId().equals(owner)).toList();
  }

  public synchronized void delete(String code, String owner) {
    repo.delete(owned(code, owner).getCode());
  }

  public synchronized void changeLimit(String code, String owner, int n) {
    if (n < 1) throw new IllegalArgumentException("Лимит должен быть больше нуля");
    ShortLink l = owned(code, owner);
    if (n < l.getClicks())
      throw new IllegalArgumentException("Новый лимит меньше текущего числа переходов");
    l.setClickLimit(n);
    repo.save(l);
  }

  public synchronized void cleanupExpired() {
    Instant now = clock.instant();
    for (ShortLink l : repo.findAll())
      if (l.expired(now)) {
        repo.delete(l.getCode());
        notify(l, "срок действия истёк; ссылка удалена");
      }
  }

  private ShortLink owned(String code, String owner) {
    ShortLink l =
        repo.find(code).orElseThrow(() -> new LinkUnavailableException("Ссылка не найдена"));
    if (!l.getOwnerId().equals(owner))
      throw new SecurityException("Нет прав: ссылка принадлежит другому пользователю");
    return l;
  }

  private void validate(String s) {
    try {
      URI u = URI.create(s);
      if (!u.isAbsolute()
          || u.getHost() == null
          || !(u.getScheme().equalsIgnoreCase("http") || u.getScheme().equalsIgnoreCase("https")))
        throw new IllegalArgumentException();
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("Введите корректный URL с http:// или https://", e);
    }
  }

  private void notify(ShortLink l, String m) {
    System.out.println("[Уведомление UUID " + l.getOwnerId() + "] " + m + " (" + l.getCode() + ")");
  }

  public String shortUrl(String code) {
    return base + code;
  }
}
