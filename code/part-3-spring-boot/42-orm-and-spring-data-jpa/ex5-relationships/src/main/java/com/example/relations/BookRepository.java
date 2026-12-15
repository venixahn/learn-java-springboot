package com.example.relations;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

	// A derived query across the relationship: Book.author.name
	List<Book> findByAuthorNameOrderByTitle(String name);

}
