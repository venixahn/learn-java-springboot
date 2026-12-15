package com.example.lifecycle;

// Pretend this class comes from a library: no Spring annotations at all.
// PoolConfig names its open/close methods in @Bean(initMethod = ..., destroyMethod = ...).
public class ConnectionPool {

	private boolean open;

	public ConnectionPool() {
		System.out.println("  ConnectionPool: constructor");
	}

	public void open() {
		open = true;
		System.out.println("  ConnectionPool: open() (initMethod)");
	}

	public void close() {
		open = false;
		System.out.println("  ConnectionPool: close() (destroyMethod)");
	}

	public boolean isOpen() {
		return open;
	}

}
