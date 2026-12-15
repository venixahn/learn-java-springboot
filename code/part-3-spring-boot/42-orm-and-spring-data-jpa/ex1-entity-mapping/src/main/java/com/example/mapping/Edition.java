package com.example.mapping;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

// One field of each common kind, to see what Hibernate turns it into.
@Entity
@Table(name = "editions")                   // without it, the table would be "edition"
public class Edition {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(length = 13, unique = true)
	private String isbn;

	private LocalDate publishedOn;           // camelCase field -> published_on column

	@Column(precision = 6, scale = 2)
	private BigDecimal price;

	private Integer pages;                   // a wrapper type: the column may be NULL

	private boolean inPrint;                 // a primitive: NOT NULL

	@Enumerated(EnumType.STRING)             // store the name, not the position
	private Genre genre;

	@Transient                               // not stored at all
	private String label;

	protected Edition() {
	}

	public Edition(String title, String isbn, LocalDate publishedOn, BigDecimal price,
			Integer pages, boolean inPrint, Genre genre) {
		this.title = title;
		this.isbn = isbn;
		this.publishedOn = publishedOn;
		this.price = price;
		this.pages = pages;
		this.inPrint = inPrint;
		this.genre = genre;
		this.label = title + " (" + genre + ")";
	}

	public Long getId() {
		return id;
	}

	@Override
	public String toString() {
		return "Edition[id=" + id + ", title=" + title + ", isbn=" + isbn + ", publishedOn=" + publishedOn
				+ ", price=" + price + ", pages=" + pages + ", inPrint=" + inPrint + ", genre=" + genre
				+ ", label=" + label + "]";
	}

}
