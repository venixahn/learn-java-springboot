package com.example.swap;

import java.util.List;

public interface BookRepository {

	List<Book> findAll();

	Book save(Book book);

}
