/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch.cross.cluster.replication.internal.helper;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.net.InetAddress;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Olivia Yu
 */
public class CrossClusterReplicationConfigurationHelperImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetLocalClusterConnectionIdWhenHostNameIsPortalAddress()
		throws Exception {

		_activate("10.0.0.1:8080,localcluster");

		Assert.assertEquals(
			"localcluster",
			_crossClusterReplicationConfigurationHelperImpl.
				getLocalClusterConnectionId(
					InetAddress.getByAddress(
						RandomTestUtil.randomString(),
						new byte[] {10, 0, 0, 1}),
					8080));
	}

	@Test
	public void testGetLocalClusterConnectionIdWhenHostNameIsPortalHostName()
		throws Exception {

		String hostName = RandomTestUtil.randomString();

		_activate(hostName + ":8080,localcluster");

		Assert.assertEquals(
			"localcluster",
			_crossClusterReplicationConfigurationHelperImpl.
				getLocalClusterConnectionId(
					InetAddress.getByAddress(
						hostName, new byte[] {10, 0, 0, 1}),
					8080));
	}

	@Test
	public void testGetLocalClusterConnectionIdWithModifiedConfiguration()
		throws Exception {

		_activate("10.0.0.2:8080," + RandomTestUtil.randomString());

		InetAddress inetAddress = InetAddress.getByAddress(
			RandomTestUtil.randomString(), new byte[] {10, 0, 0, 1});

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				CrossClusterReplicationConfigurationHelperImpl.class.getName(),
				LoggerTestUtil.OFF)) {

			Assert.assertNull(
				_crossClusterReplicationConfigurationHelperImpl.
					getLocalClusterConnectionId(inetAddress, 8080));
		}

		_activate("10.0.0.1:8080,localcluster");

		Assert.assertEquals(
			"localcluster",
			_crossClusterReplicationConfigurationHelperImpl.
				getLocalClusterConnectionId(inetAddress, 8080));
	}

	@Test
	public void testGetLocalClusterConnectionIdWithMultiplePorts()
		throws Exception {

		_activate("10.0.0.1:8080,localcluster1", "10.0.0.1:9080,localcluster2");

		InetAddress inetAddress = InetAddress.getByAddress(
			RandomTestUtil.randomString(), new byte[] {10, 0, 0, 1});

		Assert.assertEquals(
			"localcluster1",
			_crossClusterReplicationConfigurationHelperImpl.
				getLocalClusterConnectionId(inetAddress, 8080));
		Assert.assertEquals(
			"localcluster2",
			_crossClusterReplicationConfigurationHelperImpl.
				getLocalClusterConnectionId(inetAddress, 9080));
	}

	@Test
	public void testGetLocalClusterConnectionIdWithoutMatchingConfiguration()
		throws Exception {

		_activate(
			"10.0.0.1:9080," + RandomTestUtil.randomString(),
			"10.0.0.2:8080," + RandomTestUtil.randomString());

		String hostName = RandomTestUtil.randomString();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				CrossClusterReplicationConfigurationHelperImpl.class.getName(),
				LoggerTestUtil.WARN)) {

			Assert.assertNull(
				_crossClusterReplicationConfigurationHelperImpl.
					getLocalClusterConnectionId(
						InetAddress.getByAddress(
							hostName, new byte[] {10, 0, 0, 1}),
						8080));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"No local cluster connection is configured for ", hostName,
					":8080 (10.0.0.1:8080). Read operations will use the ",
					"remote cluster."),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _activate(String... localClusterConnectionConfigurations) {
		_crossClusterReplicationConfigurationHelperImpl.activate(
			HashMapBuilder.<String, Object>put(
				"ccrLocalClusterConnectionConfigurations",
				localClusterConnectionConfigurations
			).build());
	}

	private final CrossClusterReplicationConfigurationHelperImpl
		_crossClusterReplicationConfigurationHelperImpl =
			new CrossClusterReplicationConfigurationHelperImpl();

}