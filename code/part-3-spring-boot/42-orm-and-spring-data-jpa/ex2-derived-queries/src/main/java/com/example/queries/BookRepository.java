package com.example.queries;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

// Every method here is a "derived query": Spring Data parses the name at startup
// (find...By, then property names joined by And/Or, each with an optional keyword)
// and builds the query. Property names are the Java field names (year, not published_year).
public interface BookRepository extends JpaRepository<Book, Long> {

	List<Book> findByAuthor(String author);

	List<Book> findByYearLessThanOrderByYear(int year);

	List<Book> findByYearBetween(int from, int to);

	List<Book> findByTitleContainingIgnoreCase(String part);

	List<Book> findByAuthorAndYearGreaterThan(String author, int year);

	List<Book> findByAuthorStartingWithOrYearGreaterThanEqual(String prefix, int year);

	Optional<Book> findFirstByOrderByYearDesc();

	long countByAuthor(String author);

	boolean existsByTitle(String title);

	// A name that does not match a field is not a compile error (the compiler only sees
	// an interface method), but Spring Data rejects it at startup. With this method added:
	//     List<Book> findByPublisher(String publisher);
	// the application fails to start; the last two causes in the stack trace are:
	//     Caused by: org.springframework.data.repository.query.QueryCreationException: Cannot create
	//     query for method [BookRepository.findByPublisher(java.lang.String)]; No property 'publisher'
	//     found for type 'Book'
	//     Caused by: org.springframework.data.core.PropertyReferenceException: No property 'publisher'
	//     found for type 'Book'
}
