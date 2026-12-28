package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import be.baur.sds.DataNodeType;
import be.baur.sds.types.DataType;

public final class TestDataNodeTypeRegistry {

	private static final class TestNodeType extends DataNodeType<String> {
		private TestNodeType(String name, DataType<String> dataType) {
			super(name, dataType);
		}
	}

	@Test
	public void duplicateRegistrationIsRejected() {
		DataType<String> dataType = new DataType<>("RegistryDuplicate", s -> s);
		java.util.function.Function<String, DataNodeType<?>> constructor =
			name -> new TestNodeType(name, dataType);

		DataNodeType.register(constructor);
		try {
			DataNodeType.register(constructor);
			fail("Duplicate registration should throw");
		}
		catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("already registered"));
		}

		assertEquals(dataType, DataNodeType.getDataType("RegistryDuplicate"));
		assertTrue(DataNodeType.isRegistered("RegistryDuplicate"));
	}

	@Test
	public void concurrentRegistrationAllowsOneEntry() throws Exception {
		DataType<String> dataType = new DataType<>("RegistryConcurrent", s -> s);
		java.util.function.Function<String, DataNodeType<?>> constructor =
			name -> new TestNodeType(name, dataType);

		int threadCount = 16;
		ExecutorService executor = Executors.newFixedThreadPool(threadCount);
		CountDownLatch ready = new CountDownLatch(threadCount);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger successes = new AtomicInteger();
		AtomicInteger duplicates = new AtomicInteger();

		try {
			for (int i = 0; i < threadCount; i++) {
				executor.submit(() -> {
					ready.countDown();
					try {
						start.await();
						DataNodeType.register(constructor);
						successes.incrementAndGet();
					}
					catch (IllegalArgumentException expected) {
						duplicates.incrementAndGet();
					}
					catch (InterruptedException interrupted) {
						Thread.currentThread().interrupt();
						throw new RuntimeException(interrupted);
					}
				});
			}

			assertTrue(ready.await(5, TimeUnit.SECONDS));
			start.countDown();
			executor.shutdown();
			assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
		}
		finally {
			executor.shutdownNow();
		}

		assertEquals(1, successes.get());
		assertEquals(threadCount - 1, duplicates.get());
		assertEquals(dataType, DataNodeType.getDataType("RegistryConcurrent"));
	}
}
