/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.information;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.elasticsearch8.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnection;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnectionFixture;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnectionManager;
import com.liferay.portal.search.engine.ConnectionInformation;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;
import java.util.Set;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Selena Aungst
 */
public class ElasticsearchSearchEngineInformationTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() throws Exception {
		ElasticsearchConnectionFixture elasticsearchConnectionFixture =
			ElasticsearchConnectionFixture.builder(
			).clusterName(
				_CLUSTER_NAME
			).build();

		elasticsearchConnectionFixture.createNode();

		_elasticsearchConnectionFixture = elasticsearchConnectionFixture;
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_elasticsearchConnectionFixture.destroyNode();
	}

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_elasticsearchSearchEngineInformation, "configurationAdmin",
			Mockito.mock(ConfigurationAdmin.class));
		ReflectionTestUtil.setFieldValue(
			_elasticsearchSearchEngineInformation,
			"elasticsearchConfigurationWrapper",
			_elasticsearchConfigurationWrapper);
		ReflectionTestUtil.setFieldValue(
			_elasticsearchSearchEngineInformation,
			"elasticsearchConnectionManager", _elasticsearchConnectionManager);
	}

	@Test
	public void testGetConnectionInformationList() {
		ElasticsearchConnection localClusterElasticsearchConnection =
			_createElasticsearchConnection();
		ElasticsearchConnection remoteClusterElasticsearchConnection =
			_createElasticsearchConnection();

		_setUpCrossClusterReplication(
			localClusterElasticsearchConnection,
			remoteClusterElasticsearchConnection);

		List<ConnectionInformation> connectionInformationList =
			_getConnectionInformationList();

		_assertConnectionInformation(
			connectionInformationList.get(0),
			remoteClusterElasticsearchConnection, Set.of("write"));
		_assertConnectionInformation(
			connectionInformationList.get(1),
			localClusterElasticsearchConnection, Set.of("read"));

		Assert.assertEquals(
			connectionInformationList.toString(), 2,
			connectionInformationList.size());
	}

	@Test
	public void testGetConnectionInformationListWithoutLocalClusterConnection() {
		ElasticsearchConnection remoteClusterElasticsearchConnection =
			_createElasticsearchConnection();

		_setUpCrossClusterReplication(
			remoteClusterElasticsearchConnection,
			remoteClusterElasticsearchConnection);

		List<ConnectionInformation> connectionInformationList =
			_getConnectionInformationList();

		_assertConnectionInformation(
			connectionInformationList.get(0),
			remoteClusterElasticsearchConnection, Set.of("read", "write"));

		Assert.assertEquals(
			connectionInformationList.toString(), 1,
			connectionInformationList.size());
	}

	@Test
	public void testGetNodesString() {
		Mockito.when(
			_elasticsearchConnectionManager.getElasticsearchClient()
		).thenReturn(
			_elasticsearchConnectionFixture.getElasticsearchClient()
		);

		String nodesString =
			_elasticsearchSearchEngineInformation.getNodesString();

		Assert.assertTrue(nodesString, nodesString.endsWith(")]"));
		Assert.assertTrue(
			nodesString, nodesString.startsWith(_CLUSTER_NAME + ": ["));
	}

	private void _assertConnectionInformation(
		ConnectionInformation connectionInformation,
		ElasticsearchConnection elasticsearchConnection, Set<String> labels) {

		Assert.assertEquals(
			_CLUSTER_NAME, connectionInformation.getClusterName());
		Assert.assertEquals(
			elasticsearchConnection.getConnectionId(),
			connectionInformation.getConnectionId());
		Assert.assertEquals(labels, connectionInformation.getLabels());
	}

	private ElasticsearchConnection _createElasticsearchConnection() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			elasticsearchConnection.getElasticsearchClient()
		).thenReturn(
			_elasticsearchConnectionFixture.getElasticsearchClient()
		);

		return elasticsearchConnection;
	}

	private List<ConnectionInformation> _getConnectionInformationList() {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchSearchEngineInformation.class.getName(),
				LoggerTestUtil.OFF)) {

			return _elasticsearchSearchEngineInformation.
				getConnectionInformationList();
		}
	}

	private void _setUpCrossClusterReplication(
		ElasticsearchConnection localClusterElasticsearchConnection,
		ElasticsearchConnection remoteClusterElasticsearchConnection) {

		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_elasticsearchConnectionManager.getElasticsearchConnection()
		).thenReturn(
			remoteClusterElasticsearchConnection
		);

		Mockito.when(
			_elasticsearchConnectionManager.getElasticsearchConnection(true)
		).thenReturn(
			localClusterElasticsearchConnection
		);

		Mockito.when(
			_elasticsearchConnectionManager.isCrossClusterReplicationEnabled()
		).thenReturn(
			true
		);
	}

	private static final String _CLUSTER_NAME =
		"ElasticsearchSearchEngineInformationTest";

	private static ElasticsearchConnectionFixture
		_elasticsearchConnectionFixture;

	private final ElasticsearchConfigurationWrapper
		_elasticsearchConfigurationWrapper = Mockito.mock(
			ElasticsearchConfigurationWrapper.class);
	private final ElasticsearchConnectionManager
		_elasticsearchConnectionManager = Mockito.mock(
			ElasticsearchConnectionManager.class);
	private final ElasticsearchSearchEngineInformation
		_elasticsearchSearchEngineInformation =
			new ElasticsearchSearchEngineInformation();

}