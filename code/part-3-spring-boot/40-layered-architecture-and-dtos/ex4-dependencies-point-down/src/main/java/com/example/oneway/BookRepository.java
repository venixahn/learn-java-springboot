package com.example.oneway;

import java.util.List;

public interface BookRepository {

	void save(String title);

	List<String> findAll();

}
