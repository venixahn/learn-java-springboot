package com.example.bookshelf.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.bookshelf.domain.Book;

// Lesson 42: no implementation class any more. Spring Data JPA creates one at startup.
// JpaRepository<Book, Long> already declares findAll, findById, save, existsById,
// deleteById, count and more; this interface only adds the queries we need.
public interface BookRepository extends JpaRepository<Book, Long> {

	// Derived query: Spring Data reads the method name and writes the query.
	List<Book> findByAuthorContainingIgnoreCaseOrderById(String author);

	// Written by hand in JPQL: it talks about the Book class and its fields, not the table.
	@Query("select b from Book b where lower(b.title) like lower(concat('%', :word, '%')) order by b.title")
	List<Book> searchByTitle(@Param("word") String word);

}
