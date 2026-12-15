package com.example.bookshelf.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

// Lesson 42: the domain object is now a JPA entity. Hibernate maps it to the table "book".
// An entity can't be a record: JPA needs a no-argument constructor and fields it can set.
// The accessors keep the record-style names (id(), title(), ...) so that the service,
// the seeder and BookResponse compile unchanged; getTitle() style getters are more common.
@Entity
public class Book {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY) // the database's identity column picks the id
	private Long id;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, length = 100)
	private String author;

	// YEAR is a reserved word in H2 (lesson 41), so the column gets another name.
	@Column(name = "published_year", nullable = false)
	private int year;

	// For JPA only: Hibernate creates an empty object, then fills the fields from a row.
	protected Book() {
	}

	// id is null for a book that has not been saved yet; the database assigns it.
	public Book(Long id, String title, String author, int year) {
		this.id = id;
		this.title = title;
		this.author = author;
		this.year = year;
	}

	public Long id() {
		return id;
	}

	public String title() {
		return title;
	}

	public String author() {
		return author;
	}

	public int year() {
		return year;
	}

	// Changes a managed entity; Hibernate writes the change at commit (dirty checking).
	public void change(String title, String author, int year) {
		this.title = title;
		this.author = author;
		this.year = year;
	}

	@Override
	public String toString() {
		return "Book[id=" + id + ", title=" + title + ", author=" + author + ", year=" + year + "]";
	}

}
