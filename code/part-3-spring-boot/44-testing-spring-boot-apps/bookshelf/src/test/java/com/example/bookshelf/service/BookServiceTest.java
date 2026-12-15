package com.example.bookshelf.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.example.bookshelf.BookshelfProperties;
import com.example.bookshelf.domain.Book;
import com.example.bookshelf.repository.BookRepository;

// A plain unit test: no Spring, no database, no server. The test builds BookService itself,
// with a Mockito mock for the repository and a hand-written fake for the notifier.
@ExtendWith(MockitoExtension.class)
class BookServiceTest {

	@Mock
	BookRepository repository; // Mockito generates a class that implements BookRepository

	RecordingNotifier notifier;
	BookService service;

	@BeforeEach
	void setUp() {
		notifier = new RecordingNotifier();
		BookshelfProperties properties = new BookshelfProperties("hi", 2, false); // max-limit 2
		service = new BookService(repository, notifier, properties);
	}

	@Test
	void listNeverReturnsMoreThanMaxLimit() {
		when(repository.findAll(Sort.by("id"))).thenReturn(List.of(
				new Book(1L, "Effective Java", "Joshua Bloch", 2018),
				new Book(2L, "Clean Code", "Robert C. Martin", 2008),
				new Book(3L, "Head First Design Patterns", "Eric Freeman", 2004)));

		List<Book> books = service.list(null, 50);

		assertThat(books).extracting(Book::id).containsExactly(1L, 2L);
	}

	@Test
	void findThrowsForAnUnknownId() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.find(99))
				.isInstanceOf(BookNotFoundException.class)
				.hasMessage("no book with id 99");
	}

	@Test
	void addSavesABookWithoutIdAndNotifies() {
		when(repository.save(any(Book.class))).thenReturn(new Book(7L, "Refactoring", "Martin Fowler", 2018));

		Book saved = service.add("Refactoring", "Martin Fowler", 2018);

		ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
		verify(repository).save(captor.capture());
		assertThat(captor.getValue().id()).isNull(); // the database assigns the id, not the caller
		assertThat(saved.id()).isEqualTo(7L);
		assertThat(notifier.messages).containsExactly("added #7 Refactoring");
	}

	@Test
	void deleteOfAnUnknownIdDeletesNothing() {
		when(repository.findById(42L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.delete(42)).isInstanceOf(BookNotFoundException.class);

		verify(repository, never()).delete(any());
		assertThat(notifier.messages).isEmpty();
	}

}
