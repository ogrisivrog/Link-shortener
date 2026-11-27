package ru.study.shortener.repository;

import java.util.*;
import ru.study.shortener.model.ShortLink;

public interface LinkRepository {
  Optional<ShortLink> find(String code);

  List<ShortLink> findAll();

  void save(ShortLink link);

  void delete(String code);
}
