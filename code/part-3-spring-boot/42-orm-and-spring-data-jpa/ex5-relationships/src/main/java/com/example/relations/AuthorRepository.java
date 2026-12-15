package com.example.relations;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AuthorRepository extends JpaRepository<Author, Long> {

	List<Author> findAllByOrderByName();

	// "join fetch": load the authors AND their books in one query.
	@Query("select distinct a from Author a left join fetch a.books order by a.name")
	List<Author> findAllWithBooks();

}
