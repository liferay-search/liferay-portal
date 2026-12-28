/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.Endpoint;

import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.concurrent.CompletableFuture;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Selena Aungst
 */
public class DrainingElasticsearchTransportTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_drainingElasticsearchTransport = new DrainingElasticsearchTransport(
			_elasticsearchTransport);
	}

	@Test
	public void testClose() throws Exception {
		_drainingElasticsearchTransport.close();
		_drainingElasticsearchTransport.close();

		Mockito.verify(
			_elasticsearchTransport
		).close();
	}

	@Test
	public void testCloseWithFailedRequest() throws Exception {
		IOException ioException1 = new IOException();

		Mockito.when(
			_elasticsearchTransport.performRequest(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenAnswer(
			invocationOnMock -> {
				_drainingElasticsearchTransport.close();

				throw ioException1;
			}
		);

		try {
			_drainingElasticsearchTransport.performRequest(
				new Object(), Mockito.mock(Endpoint.class), null);

			Assert.fail();
		}
		catch (IOException ioException2) {
			Assert.assertSame(ioException1, ioException2);
		}

		Mockito.verify(
			_elasticsearchTransport
		).close();
	}

	@Test
	public void testCloseWithFailedRequestAsync() throws Exception {
		CompletableFuture<Object> completableFuture = new CompletableFuture<>();

		Mockito.when(
			_elasticsearchTransport.performRequestAsync(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			completableFuture
		);

		_drainingElasticsearchTransport.performRequestAsync(
			new Object(), Mockito.mock(Endpoint.class), null);

		_drainingElasticsearchTransport.close();

		Mockito.verify(
			_elasticsearchTransport, Mockito.never()
		).close();

		completableFuture.completeExceptionally(new IOException());

		Mockito.verify(
			_elasticsearchTransport
		).close();
	}

	@Test
	public void testCloseWithRunningRequest() throws Exception {
		Object response = new Object();

		Mockito.when(
			_elasticsearchTransport.performRequest(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenAnswer(
			invocationOnMock -> {
				_drainingElasticsearchTransport.close();

				Mockito.verify(
					_elasticsearchTransport, Mockito.never()
				).close();

				return response;
			}
		);

		Assert.assertSame(
			response,
			_drainingElasticsearchTransport.performRequest(
				new Object(), Mockito.mock(Endpoint.class), null));

		Mockito.verify(
			_elasticsearchTransport
		).close();
	}

	@Test
	public void testCloseWithRunningRequestAsync() throws Exception {
		CompletableFuture<Object> completableFuture = new CompletableFuture<>();

		Mockito.when(
			_elasticsearchTransport.performRequestAsync(
				Mockito.any(), Mockito.any(), Mockito.any())
		).thenReturn(
			completableFuture
		);

		_drainingElasticsearchTransport.performRequestAsync(
			new Object(), Mockito.mock(Endpoint.class), null);

		_drainingElasticsearchTransport.close();

		Mockito.verify(
			_elasticsearchTransport, Mockito.never()
		).close();

		completableFuture.complete(null);

		Mockito.verify(
			_elasticsearchTransport
		).close();
	}

	private DrainingElasticsearchTransport _drainingElasticsearchTransport;
	private final ElasticsearchTransport _elasticsearchTransport = Mockito.mock(
		ElasticsearchTransport.class);

}