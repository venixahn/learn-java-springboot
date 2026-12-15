package com.example.bookshelf.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.example.bookshelf.domain.Book;
import com.example.bookshelf.service.BookNotFoundException;
import com.example.bookshelf.service.BookService;

// A web slice: Spring MVC with BookController and ApiExceptionHandler, but no service,
// no repository, no database and no real server. MockMvcTester sends requests straight
// to the DispatcherServlet and checks the responses with AssertJ.
@WebMvcTest(BookController.class)
class BookControllerTest {

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	BookService service; // a Mockito mock, registered as the BookService bean

	@Test
	void getReturnsTheBookAsJson() {
		when(service.find(1)).thenReturn(new Book(1L, "Effective Java", "Joshua Bloch", 2018));

		assertThat(mvc.get().uri("/books/1"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}""");
	}

	@Test
	void unknownIdIsA404Problem() {
		when(service.find(99)).thenThrow(new BookNotFoundException(99));

		assertThat(mvc.get().uri("/books/99"))
				.hasStatus(HttpStatus.NOT_FOUND)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"title":"Book not found","status":404,"detail":"no book with id 99"}""");
	}

	@Test
	void createReturns201WithLocation() {
		when(service.add("Refactoring", "Martin Fowler", 2018))
				.thenReturn(new Book(4L, "Refactoring", "Martin Fowler", 2018));

		assertThat(mvc.post().uri("/books")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"title":"Refactoring","author":"Martin Fowler","year":2018}"""))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/books/4")
				.bodyJson().extractingPath("$.id").isEqualTo(4);
	}

	@Test
	void invalidBookIsA400WithFieldErrorsAndNeverReachesTheService() {
		assertThat(mvc.post().uri("/books")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"title":"","author":"Martin Fowler","year":1200}"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().isLenientlyEqualTo("""
						{"status":400,"errors":{"title":"must not be blank",
						 "year":"must be greater than or equal to 1450"}}""");

		verifyNoInteractions(service);
	}

	@Test
	void deleteIs204() {
		assertThat(mvc.delete().uri("/books/2")).hasStatus(HttpStatus.NO_CONTENT);
		verify(service).delete(2);
	}

}
