package ru.otus.java.basic.webdiploma.repository;

import ru.otus.java.basic.webdiploma.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Long> {
}
