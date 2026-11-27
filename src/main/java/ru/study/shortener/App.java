package ru.study.shortener;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.*;
import java.time.Clock;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import ru.study.shortener.model.ShortLink;
import ru.study.shortener.repository.JsonLinkRepository;
import ru.study.shortener.service.*;

public class App {
  public static void main(String[] args) throws Exception {
    Properties p = new Properties();
    try (var in = Files.newInputStream(Path.of("config.properties"))) {
      p.load(in);
    }
    Duration ttl = Duration.ofSeconds(Long.parseLong(p.getProperty("link.ttl.seconds", "86400")));
    int def = Integer.parseInt(p.getProperty("link.click.limit.default", "10"));
    String base = p.getProperty("link.base.url", "http://localhost:8080/");
    long interval = Math.max(1, Long.parseLong(p.getProperty("cleanup.interval.seconds", "30")));
    Path storage = Path.of(p.getProperty("storage.file", "data/links.json"));
    LinkService s =
        new LinkService(
            new JsonLinkRepository(storage), new UrlShortener(), Clock.systemUTC(), ttl, def, base);
    String user = loadId();
    ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    scheduler.scheduleAtFixedRate(s::cleanupExpired, interval, interval, TimeUnit.SECONDS);
    System.out.println("Link Shortener | UUID: " + user + " | help — команды");
    try (Scanner sc = new Scanner(System.in)) {
      while (true) {
        System.out.print("> ");
        if (!sc.hasNextLine()) break;
        String line = sc.nextLine().trim();
        if (line.isEmpty()) continue;
        if (line.equalsIgnoreCase("exit")) break;
        try {
          String[] a = line.split("\\s+");
          switch (a[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help();
            case "create" -> {
              if (a.length < 2 || a.length > 3)
                throw new IllegalArgumentException("create <URL> [лимит]");
              Integer n = a.length == 3 ? Integer.parseInt(a[2]) : null;
              ShortLink l = s.create(a[1], user, n);
              System.out.println(
                  "Создано: " + s.shortUrl(l.getCode()) + " | действует до " + l.getExpiresAt());
            }
            case "list" -> {
              List<ShortLink> ls = s.list(user);
              if (ls.isEmpty()) System.out.println("Активных ссылок нет");
              for (ShortLink l : ls)
                System.out.printf(
                    "%s -> %s | %d/%d | до %s%n",
                    s.shortUrl(l.getCode()),
                    l.getOriginalUrl(),
                    l.getClicks(),
                    l.getClickLimit(),
                    l.getExpiresAt());
            }
            case "open" -> {
              if (a.length != 2) throw new IllegalArgumentException("open <код или URL>");
              String code = a[1].substring(a[1].lastIndexOf('/') + 1);
              String target = s.visit(code);
              if (!Desktop.isDesktopSupported())
                throw new IllegalStateException("Открытие браузера недоступно");
              Desktop.getDesktop().browse(URI.create(target));
            }
            case "limit" -> {
              if (a.length != 3) throw new IllegalArgumentException("limit <код> <число>");
              s.changeLimit(a[1], user, Integer.parseInt(a[2]));
              System.out.println("Лимит изменён");
            }
            case "delete" -> {
              if (a.length != 2) throw new IllegalArgumentException("delete <код>");
              s.delete(a[1], user);
              System.out.println("Удалено");
            }
            default -> System.out.println("Команда не найдена. Введите help");
          }
        } catch (Exception e) {
          System.out.println("Ошибка: " + e.getMessage());
        }
      }
    } finally {
      scheduler.shutdownNow();
    }
  }

  private static String loadId() throws Exception {
    Path f = Path.of(".user-id");
    if (Files.exists(f)) return Files.readString(f).trim();
    String id = UUID.randomUUID().toString();
    Files.writeString(f, id);
    return id;
  }

  private static void help() {
    System.out.println(
        "create <URL> [лимит] | list | open <код> | limit <код> <число> | delete <код> | help | exit");
  }
}
