package ru.study.shortener.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import ru.study.shortener.model.ShortLink;

public class JsonLinkRepository implements LinkRepository {
  private final Path file;
  private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
  private final Map<String, ShortLink> links = new HashMap<>();

  public JsonLinkRepository(Path f) {
    file = f;
    try {
      if (Files.exists(f)) {
        List<ShortLink> a = mapper.readValue(f.toFile(), new TypeReference<>() {});
        a.forEach(x -> links.put(x.getCode(), x));
      }
    } catch (IOException e) {
      throw new IllegalStateException("Ошибка чтения хранилища", e);
    }
  }

  private synchronized void flush() {
    try {
      if (file.getParent() != null) Files.createDirectories(file.getParent());
      Path t = file.resolveSibling(file.getFileName() + ".tmp");
      mapper.writeValue(t.toFile(), links.values());
      Files.move(t, file, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new IllegalStateException("Ошибка сохранения", e);
    }
  }

  public synchronized Optional<ShortLink> find(String c) {
    return Optional.ofNullable(links.get(c));
  }

  public synchronized List<ShortLink> findAll() {
    return new ArrayList<>(links.values());
  }

  public synchronized void save(ShortLink l) {
    links.put(l.getCode(), l);
    flush();
  }

  public synchronized void delete(String c) {
    links.remove(c);
    flush();
  }
}
