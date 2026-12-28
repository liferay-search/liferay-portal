/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.connection;

import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.Endpoint;
import co.elastic.clients.transport.TransportOptions;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;

import java.io.IOException;

import java.util.concurrent.CompletableFuture;

/**
 * @author Selena Aungst
 */
public class DrainingElasticsearchTransport implements ElasticsearchTransport {

	public DrainingElasticsearchTransport(
		ElasticsearchTransport elasticsearchTransport) {

		_elasticsearchTransport = elasticsearchTransport;
	}

	@Override
	public void close() throws IOException {
		synchronized (this) {
			_closing = true;
		}

		_closeIfIdle();
	}

	@Override
	public JsonpMapper jsonpMapper() {
		return _elasticsearchTransport.jsonpMapper();
	}

	@Override
	public TransportOptions options() {
		return _elasticsearchTransport.options();
	}

	@Override
	public <RequestT, ResponseT, ErrorT> ResponseT performRequest(
			RequestT requestT, Endpoint<RequestT, ResponseT, ErrorT> endpoint,
			TransportOptions transportOptions)
		throws IOException {

		_startRequest();

		try {
			return _elasticsearchTransport.performRequest(
				requestT, endpoint, transportOptions);
		}
		finally {
			_finishRequest();
		}
	}

	@Override
	public <RequestT, ResponseT, ErrorT> CompletableFuture<ResponseT>
		performRequestAsync(
			RequestT requestT, Endpoint<RequestT, ResponseT, ErrorT> endpoint,
			TransportOptions transportOptions) {

		_startRequest();

		try {
			CompletableFuture<ResponseT> completableFuture =
				_elasticsearchTransport.performRequestAsync(
					requestT, endpoint, transportOptions);

			return completableFuture.whenComplete(
				(response, throwable) -> _finishRequest());
		}
		catch (RuntimeException runtimeException) {
			_finishRequest();

			throw runtimeException;
		}
	}

	private void _closeIfIdle() throws IOException {
		synchronized (this) {
			if (_closed || !_closing || (_requestsCount > 0)) {
				return;
			}

			_closed = true;
		}

		_elasticsearchTransport.close();
	}

	private void _finishRequest() {
		synchronized (this) {
			_requestsCount--;
		}

		try {
			_closeIfIdle();
		}
		catch (IOException ioException) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to close transport", ioException);
			}
		}
	}

	private void _startRequest() {
		synchronized (this) {
			_requestsCount++;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DrainingElasticsearchTransport.class);

	private boolean _closed;
	private boolean _closing;
	private final ElasticsearchTransport _elasticsearchTransport;
	private int _requestsCount;

}