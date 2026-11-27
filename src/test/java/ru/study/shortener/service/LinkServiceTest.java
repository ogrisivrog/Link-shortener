package ru.study.shortener.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import ru.study.shortener.model.ShortLink;
import ru.study.shortener.repository.LinkRepository;

class LinkServiceTest {
  Memory repo;
  FakeClock clock;
  LinkService service;
  String owner = UUID.randomUUID().toString();

  @BeforeEach
  void setup() {
    repo = new Memory();
    clock = new FakeClock(Instant.parse("2025-01-01T00:00:00Z"));
    service = new LinkService(repo, new UrlShortener(), clock, Duration.ofHours(1), 2, "http://s/");
  }

  @Test
  void createsAndResolves() {
    var l = service.create("https://example.com", owner, null);
    assertEquals("https://example.com", service.visit(l.getCode()));
  }

  @Test
  void codeUniqueAcrossUsers() {
    var a = service.create("https://example.com", owner, 2);
    var b = service.create("https://example.com", UUID.randomUUID().toString(), 2);
    assertNotEquals(a.getCode(), b.getCode());
  }

  @Test
  void countsClicks() {
    var l = service.create("https://a.com", owner, 2);
    service.visit(l.getCode());
    assertEquals(1, repo.find(l.getCode()).orElseThrow().getClicks());
  }

  @Test
  void blocksAtLimit() {
    var l = service.create("https://a.com", owner, 1);
    service.visit(l.getCode());
    assertThrows(LinkUnavailableException.class, () -> service.visit(l.getCode()));
  }

  @Test
  void expiredOnVisitIsRemoved() {
    var l = service.create("https://a.com", owner, 2);
    clock.add(Duration.ofHours(1));
    assertThrows(LinkUnavailableException.class, () -> service.visit(l.getCode()));
    assertTrue(repo.find(l.getCode()).isEmpty());
  }

  @Test
  void cleanupRemovesExpired() {
    var l = service.create("https://a.com", owner, 2);
    clock.add(Duration.ofHours(2));
    service.cleanupExpired();
    assertTrue(repo.find(l.getCode()).isEmpty());
  }

  @Test
  void listFiltersOwner() {
    service.create("https://a.com", owner, 2);
    service.create("https://b.com", UUID.randomUUID().toString(), 2);
    assertEquals(1, service.list(owner).size());
  }

  @Test
  void ownerCanDelete() {
    var l = service.create("https://a.com", owner, 2);
    service.delete(l.getCode(), owner);
    assertTrue(repo.find(l.getCode()).isEmpty());
  }

  @Test
  void foreignCannotDelete() {
    var l = service.create("https://a.com", owner, 2);
    assertThrows(
        SecurityException.class, () -> service.delete(l.getCode(), UUID.randomUUID().toString()));
  }

  @Test
  void ownerChangesLimit() {
    var l = service.create("https://a.com", owner, 2);
    service.changeLimit(l.getCode(), owner, 4);
    assertEquals(4, repo.find(l.getCode()).orElseThrow().getClickLimit());
  }

  @Test
  void foreignCannotChangeLimit() {
    var l = service.create("https://a.com", owner, 2);
    assertThrows(
        SecurityException.class,
        () -> service.changeLimit(l.getCode(), UUID.randomUUID().toString(), 4));
  }

  @Test
  void rejectsZeroLimit() {
    assertThrows(IllegalArgumentException.class, () -> service.create("https://a.com", owner, 0));
  }

  @Test
  void rejectsBadScheme() {
    assertThrows(IllegalArgumentException.class, () -> service.create("ftp://a.com", owner, 2));
  }

  @Test
  void rejectsMalformedUrl() {
    assertThrows(IllegalArgumentException.class, () -> service.create("not url", owner, 2));
  }

  @Test
  void rejectsBlankOwner() {
    assertThrows(IllegalArgumentException.class, () -> service.create("https://a.com", " ", 2));
  }

  @Test
  void shortUrlUsesBase() {
    var l = service.create("https://a.com", owner, 2);
    assertEquals("http://s/" + l.getCode(), service.shortUrl(l.getCode()));
  }

  @Test
  void cannotLowerLimitBelowClicks() {
    var l = service.create("https://a.com", owner, 2);
    service.visit(l.getCode());
    assertThrows(IllegalArgumentException.class, () -> service.changeLimit(l.getCode(), owner, 0));
  }

  static class Memory implements LinkRepository {
    Map<String, ShortLink> m = new HashMap<>();

    public Optional<ShortLink> find(String c) {
      return Optional.ofNullable(m.get(c));
    }

    public List<ShortLink> findAll() {
      return new ArrayList<>(m.values());
    }

    public void save(ShortLink l) {
      m.put(l.getCode(), l);
    }

    public void delete(String c) {
      m.remove(c);
    }
  }

  static class FakeClock extends Clock {
    Instant n;

    FakeClock(Instant i) {
      n = i;
    }

    void add(Duration d) {
      n = n.plus(d);
    }

    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    public Clock withZone(ZoneId z) {
      return this;
    }

    public Instant instant() {
      return n;
    }
  }
}
